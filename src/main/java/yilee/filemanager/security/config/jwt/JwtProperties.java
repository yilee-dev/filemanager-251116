package yilee.filemanager.security.config.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
        String issuer,
        AccessTokenProperties accessToken,
        RefreshTokenProperties refreshToken,
        String publicKeyPem,
        String privateKeyPem
) {
    public record AccessTokenProperties(long expiryMinutes) {}
    public record RefreshTokenProperties(long expiryMinutes) {}
}
