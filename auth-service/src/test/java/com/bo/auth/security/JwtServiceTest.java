package com.bo.auth.security;

import com.bo.common.security.Role;
import com.bo.common.security.jwt.JwtProperties;
import com.bo.common.security.jwt.JwtService;
import com.bo.common.security.jwt.JwtUser;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** common-lib's JwtService (tested here because common-lib has no test setup). */
class JwtServiceTest {

    private static JwtService service(String secret, String issuer, long expirationSeconds) {
        JwtProperties p = new JwtProperties();
        p.setSecret(secret);
        p.setIssuer(issuer);
        p.setExpirationSeconds(expirationSeconds);
        return new JwtService(p);
    }

    private static final String SECRET = "test-secret-test-secret-test-secret-123";
    private final JwtService jwt = service(SECRET, "bo-copilot-auth", 3600);

    @Test
    void tokenRoundTripKeepsUserAndRole() {
        JwtUser user = jwt.parseUser(jwt.generateToken("supervisor1", 7L, Role.SUPERVISOR));
        assertThat(user.username()).isEqualTo("supervisor1");
        assertThat(user.userId()).isEqualTo(7L);
        assertThat(user.role()).isEqualTo(Role.SUPERVISOR);
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwt.generateToken("maker1", 1L, Role.MAKER);
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("aaa") ? "bbb" : "aaa");
        assertThatThrownBy(() -> jwt.decode(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String token = service("another-secret-another-secret-another-1", "bo-copilot-auth", 3600)
                .generateToken("maker1", 1L, Role.MAKER);
        assertThatThrownBy(() -> jwt.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        String token = service(SECRET, "bo-copilot-auth", -60).generateToken("maker1", 1L, Role.MAKER);
        assertThatThrownBy(() -> jwt.decode(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void wrongIssuerIsRejected() {
        String token = service(SECRET, "someone-else", 3600).generateToken("maker1", 1L, Role.MAKER);
        assertThatThrownBy(() -> jwt.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void serviceTokenHasNoRoleSoItIsNotAUser() {
        String token = jwt.generateServiceToken("system:request-service", JwtService.SCOPE_AUDIT_WRITE);
        assertThatThrownBy(() -> jwt.parseUser(token)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shortSecretIsRefusedAtStartup() {
        assertThatThrownBy(() -> service("too-short", "x", 60)).isInstanceOf(IllegalStateException.class);
    }
}
