package com.bo.common.security.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Shared JWT settings (prefix {@code app.jwt}). Every service must use the same secret,
 * because the same key signs tokens (auth-service) and verifies them (all services + gateway).
 */
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** HMAC-SHA256 secret, at least 32 bytes. Override with JWT_SECRET outside local dev. */
    private String secret = "local-dev-only-change-me-bo-copilot-jwt-secret-0123456789";

    /** Value of the "iss" claim; tokens with another issuer are rejected. */
    private String issuer = "bo-copilot-auth";

    /** Token lifetime in seconds. */
    private long expirationSeconds = 3600;

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }

    public String getIssuer() { return issuer; }
    public void setIssuer(String issuer) { this.issuer = issuer; }

    public long getExpirationSeconds() { return expirationSeconds; }
    public void setExpirationSeconds(long expirationSeconds) { this.expirationSeconds = expirationSeconds; }
}
