package com.bo.common.security.jwt;

import com.bo.common.security.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Creates and validates the platform's JWTs with jjwt (HS256, shared secret).
 * Claims: sub = username, userId, role (e.g. "MAKER"), iss, iat, exp.
 */
public class JwtService {

    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_SCOPE = "scope";
    public static final String SCOPE_AUDIT_WRITE = "audit:write";
    public static final String SCOPE_USERS_READ = "users:read";

    private final JwtProperties properties;
    private final SecretKey key;
    private final JwtParser parser;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.key = secretKey(properties.getSecret());
        this.parser = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(properties.getIssuer())
                .build();
    }

    /** Signs a new access token for the given user. */
    public String generateToken(String username, Long userId, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(username)
                .claim(CLAIM_USER_ID, userId)
                .claim(CLAIM_ROLE, role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(properties.getExpirationSeconds())))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }


    /** Signs a service-to-service token identified by {@code sub} and {@code scope} (no user role). */
    public String generateServiceToken(String subject, String scope) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(subject)
                .claim(CLAIM_SCOPE, scope)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(properties.getExpirationSeconds())))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * Verifies signature, issuer and expiry and returns the token's claims.
     * Throws {@link JwtException} (or IllegalArgumentException for blank input) if invalid.
     */
    public Claims decode(String token) {
        return parser.parseSignedClaims(token).getPayload();
    }

    /** Validates the token and maps its claims to a {@link JwtUser}; throws if the role is missing or unknown. */
    public JwtUser parseUser(String token) {
        Claims claims = decode(token);
        Number userId = claims.get(CLAIM_USER_ID, Number.class);
        String role = claims.get(CLAIM_ROLE, String.class);
        if (role == null) {
            throw new IllegalArgumentException("JWT has no role claim");
        }
        return new JwtUser(
                claims.getSubject(),
                userId == null ? null : userId.longValue(),
                Role.valueOf(role));   // unknown role -> IllegalArgumentException -> token rejected
    }

    /** Returns true when the token is valid, without throwing. */
    public boolean isValid(String token) {
        try {
            decode(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public long getExpirationSeconds() {
        return properties.getExpirationSeconds();
    }

    private static SecretKey secretKey(String secret) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes for HS256");
        }
        return Keys.hmacShaKeyFor(bytes);
    }
}
