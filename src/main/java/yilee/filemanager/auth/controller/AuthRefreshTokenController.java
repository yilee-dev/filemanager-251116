package yilee.filemanager.auth.controller;

import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import yilee.filemanager.exception.jwt.CustomJwtException;
import yilee.filemanager.member.domain.dto.MemberDto;
import yilee.filemanager.member.domain.entity.Member;
import yilee.filemanager.member.repository.MemberRepository;
import yilee.filemanager.utils.JwtHelper;

import java.util.Date;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
public class AuthRefreshTokenController {
    private final JwtHelper jwtHelper;
    private final MemberRepository memberRepository;


    @PreAuthorize("permitAll()")
    @PostMapping("/api/v1/tokens/refresh")
    public Map<String, Object> refresh(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam("refreshToken") String refreshToken
    ) {
        if (!StringUtils.hasText(refreshToken)) {
            throw new CustomJwtException("EMPTY_REFRESH_TOKEN");
        }

        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            throw new CustomJwtException("INVALID_ACCESS_TOKEN");
        }

        String accessToken = authHeader.substring("Bearer ".length()).trim();

        if (!isAccessTokenExpired(accessToken)) {
            return Map.of(
                    "accessToken", accessToken,
                    "refreshToken", refreshToken
            );
        }

        Claims refreshClaims = jwtHelper.validateAndGetClaims(refreshToken);

        String tokenType = refreshClaims.get("type", String.class);
        if (!"REFRESH".equals(tokenType)) {
            throw new CustomJwtException("INVALID_REFRESH_TOKEN_TYPE");
        }

        String sub = refreshClaims.get("sub", String.class);
        if (!StringUtils.hasText(sub)) {
            throw new CustomJwtException("INVALID_REFRESH_TOKEN_SUBJECT");
        }

        Long userId;
        try {
            userId = Long.parseLong(sub);
        } catch (NumberFormatException e) {
            throw new CustomJwtException("INVALID_REFRESH_TOKEN_SUBJECT");
        }

        Member member = memberRepository.findById(userId)
                .orElseThrow(() -> new CustomJwtException("USER_NOT_FOUND"));

        MemberDto memberDto = new MemberDto(
                member.getId(),
                member.getEmail(),
                member.getNickname(),
                null,
                member.getMemberRoles(),
                member.getJoinedAt()
        );

        String newAccessToken = jwtHelper.generateAccessToken(memberDto);

        boolean shouldRotateRefresh = isRefreshTokenAlmostExpired(refreshClaims);
        String newRefreshToken = shouldRotateRefresh
                ? jwtHelper.generateRefreshToken(memberDto)
                : refreshToken;

        return Map.of(
                "accessToken", newAccessToken,
                "refreshToken", newRefreshToken
        );
    }

    private boolean isAccessTokenExpired(String token) {
        try {
            Claims claims = jwtHelper.validateAndGetClaims(token);

            String type = claims.get("type", String.class);
            if (!"ACCESS".equals(type)) {
                throw new CustomJwtException("INVALID_ACCESS_TOKEN_TYPE");
            }
            return false;
        } catch (CustomJwtException e) {
            if ("TOKEN_EXPIRED".equals(e.getMessage())) {
                return true;
            }
            throw e;
        }
    }

    private boolean isRefreshTokenAlmostExpired(Claims refreshClaims) {
        Date expDate = refreshClaims.getExpiration();
        if (expDate == null) return true;

        long gapMillis = expDate.getTime() - System.currentTimeMillis();
        long leftMinutes = gapMillis / (1000 * 60);

        log.info("Refresh token expDate={}, leftMinutes={}", expDate, leftMinutes);

        return leftMinutes < 5;
    }
}
