package yilee.filemanager.utils;

import io.jsonwebtoken.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import yilee.filemanager.exception.jwt.CustomJwtException;
import yilee.filemanager.member.domain.dto.MemberDto;
import yilee.filemanager.security.config.jwt.JwtProperties;
import yilee.filemanager.security.config.jwt.PemKeyLoader;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class JwtHelper {
    private final JwtProperties jwtProperties;

    private PrivateKey privateKey;
    private PublicKey publicKey;
    private JwtParser jwtParser;

    @PostConstruct
    void init() {
        this.privateKey = PemKeyLoader.loadPrivateKeyFromPem(jwtProperties.privateKeyPem());
        this.publicKey = PemKeyLoader.loadPublicKeyFromPem(jwtProperties.publicKeyPem());

        this.jwtParser = Jwts.parser()
                .requireIssuer(jwtProperties.issuer())
                .verifyWith(publicKey)
                .build();
    }

    private String generateToken(Map<String, Object> claims, long expiryMinutes) {
        Instant now = Instant.now();

        return Jwts.builder()
                .claims(claims)
                .issuer(jwtProperties.issuer())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiryMinutes, ChronoUnit.MINUTES)))
                .signWith(privateKey, Jwts.SIG.RS256)   // jjwt 0.12.x 스타일
                .compact();
    }

    public String generateAccessToken(MemberDto member) {
        Map<String, Object> claims = Map.of(
                "sub", String.valueOf(member.id()),
                "email", member.email(),
                "nickname", member.nickname(),
                "roles", member.memberRoles(),
                "type", "ACCESS"
        );
        return generateToken(claims, jwtProperties.accessToken().expiryMinutes());
    }

    public String generateRefreshToken(MemberDto member) {
        Map<String, Object> claims = Map.of(
                "sub", String.valueOf(member.id()),
                "type", "REFRESH"
        );
        return generateToken(claims, jwtProperties.refreshToken().expiryMinutes());
    }

    public Claims validateAndGetClaims(String token) {
        try {
            return jwtParser.parseSignedClaims(token).getPayload();
        } catch (ExpiredJwtException e) {
            throw new CustomJwtException("TOKEN_EXPIRED");
        } catch (SecurityException | MalformedJwtException e) {
            throw new CustomJwtException("TOKEN_INVALID");
        } catch (JwtException e) {
            throw new CustomJwtException("TOKEN_INVALID");
        } catch (Exception e) {
            throw new CustomJwtException("TOKEN_ERROR");
        }
    }

    public enum TokenStatus { VALID, EXPIRED, INVALID }
}
