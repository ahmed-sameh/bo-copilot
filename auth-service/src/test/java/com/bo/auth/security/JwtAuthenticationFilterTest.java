package com.bo.auth.security;

import com.bo.common.security.Role;
import com.bo.common.security.jwt.JwtAuthenticationFilter;
import com.bo.common.security.jwt.JwtProperties;
import com.bo.common.security.jwt.JwtService;
import com.bo.common.security.jwt.JwtUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

/** common-lib's JwtAuthenticationFilter (tested here because common-lib has no test setup). */
class JwtAuthenticationFilterTest {

    private final JwtService jwt = jwtService();
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt);

    private static JwtService jwtService() {
        JwtProperties p = new JwtProperties();
        p.setSecret("test-secret-test-secret-test-secret-123");
        p.setIssuer("bo-copilot-auth");
        p.setExpirationSeconds(3600);
        return new JwtService(p);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private Authentication run(String authorizationHeader) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/requests");
        if (authorizationHeader != null) {
            request.addHeader("Authorization", authorizationHeader);
        }
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        assertThat(chain.getRequest()).as("filter must always continue the chain").isNotNull();
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void validUserTokenAuthenticatesWithRole() throws Exception {
        Authentication auth = run("Bearer " + jwt.generateToken("checker1", 9L, Role.CHECKER));

        assertThat(auth).isNotNull();
        assertThat(auth.getPrincipal()).isEqualTo(new JwtUser("checker1", 9L, Role.CHECKER));
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_CHECKER");
    }

    @Test
    void serviceTokenGetsScopesButNoRole() throws Exception {
        Authentication auth = run("Bearer " + jwt.generateServiceToken(
                "system:request-service", JwtService.SCOPE_AUDIT_WRITE + " " + JwtService.SCOPE_USERS_READ));

        assertThat(auth.getPrincipal()).isEqualTo("system:request-service");
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("SCOPE_audit:write", "SCOPE_users:read");
    }

    @Test
    void missingHeaderLeavesRequestAnonymous() throws Exception {
        assertThat(run(null)).isNull();
    }

    @Test
    void nonBearerHeaderIsIgnored() throws Exception {
        assertThat(run("Basic dXNlcjpwYXNz")).isNull();
    }

    @Test
    void invalidTokenLeavesRequestAnonymous() throws Exception {
        assertThat(run("Bearer not-a-jwt")).isNull();
    }

    @Test
    void emptyBearerTokenLeavesRequestAnonymous() throws Exception {
        assertThat(run("Bearer ")).isNull();
    }
}
