package yilee.filemanager.security.filter;

import com.google.gson.Gson;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.GsonHttpMessageConverter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.PatternMatchUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import yilee.filemanager.exception.jwt.CustomJwtException;
import yilee.filemanager.member.domain.dto.MemberDto;
import yilee.filemanager.member.domain.enums.MemberRole;
import yilee.filemanager.utils.JwtHelper;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
    private final JwtHelper jwtHelper;

    private static final Map<String, Set<String>> WHITE_LIST = Map.of(
            "/api/v1/sessions", Set.of("POST"),
            "/api/v1/members", Set.of("POST"),
            "/api/v1/tokens/refresh", Set.of("POST"),
            "/css/*", Set.of("GET"),
            "/js/*", Set.of("GET"),
            "/*.ico", Set.of("GET")
    );

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String requestURI = request.getRequestURI();
        String method = request.getMethod();

        return isWhiteListed(requestURI, method);
    }

    private boolean isWhiteListed(String uri, String method) {
        for (Map.Entry<String, Set<String>> entry : WHITE_LIST.entrySet()) {
            String whitePath = entry.getKey();
            Set<String> allowedMethods = entry.getValue();

            if (PatternMatchUtils.simpleMatch(whitePath, uri) && allowedMethods.contains(method)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String authorization = request.getHeader("Authorization");

        try {
            if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
                filterChain.doFilter(request, response);
                return;
            }

            String token = authorization.substring("Bearer ".length()).trim();

            Claims claims = jwtHelper.validateAndGetClaims(token);

            String tokenType = claims.get("type", String.class);
            if (!"ACCESS".equals(tokenType)) {
                throw new CustomJwtException("INVALID_TOKEN_TYPE");
            }

            Long userId = extractUserId(claims);
            String email = claims.get("email", String.class);
            String nickname = claims.get("nickname", String.class);
            Boolean isDisabled = claims.get("isDisabled", Boolean.class);
            String joinedAtStr = claims.get("joinedAt", String.class);
            LocalDateTime joinedAt = joinedAtStr != null ? LocalDateTime.parse(joinedAtStr) : null;

            if (Boolean.TRUE.equals(isDisabled)) {
                throw new CustomJwtException("DISABLED_ACCOUNT");
            }

            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles", List.class);
            List<String> safeRoles = roles != null ? roles : List.of();

            log.debug("Authenticated user id={}, roles={}", userId, safeRoles);

            Set<MemberRole> memberRoles = Optional.ofNullable(roles)
                    .orElse(List.of())
                    .stream()
                    .map(MemberRole::valueOf)
                    .collect(Collectors.toSet());

            MemberDto memberDto = new MemberDto(userId, email, nickname, null, memberRoles, joinedAt);

            List<GrantedAuthority> authorities = safeRoles.stream()
                    .filter(Objects::nonNull)
                    .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(memberDto, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authentication);

            filterChain.doFilter(request, response);

        } catch (CustomJwtException e) {
            log.info("JWT check failed: {}", e.getMessage());
            writeUnauthorized(response, e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected JWT check error", e);
            writeUnauthorized(response, "ERROR_ACCESS_TOKEN");
        }
    }

    private Long extractUserId(Claims claims) {
        Object sub = claims.get("sub");
        if (sub instanceof Number n) {
            return n.longValue();
        }
        if (sub instanceof String s) {
            try {
                return Long.parseLong(s);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private void writeUnauthorized(HttpServletResponse response, String errorCode) throws IOException {
        Gson gson = new GsonHttpMessageConverter().getGson();
        String jsonStr = gson.toJson(Map.of("error", errorCode));

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpStatus.UNAUTHORIZED.value());

        try (PrintWriter writer = response.getWriter()) {
            writer.println(jsonStr);
        }
    }
}
