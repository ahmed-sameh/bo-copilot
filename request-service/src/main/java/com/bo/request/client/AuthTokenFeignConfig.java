package com.bo.request.client;

import com.bo.common.security.jwt.JwtService;
import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;

/**
 * Feign config for {@link AuthServiceClient} only. Deliberately not a @Configuration, so it is not
 * applied to every Feign client.
 *
 * Calls are signed with a short service token instead of forwarding the caller's JWT, because the
 * pending-assignment job runs with no HTTP request (and no user token) behind it. The token has no
 * role, only scopes: audit:write (audit-service) and users:read (auth-service's checker list).
 */
public class AuthTokenFeignConfig {

    static final String SERVICE_SUBJECT = "system:request-service";
    static final String SCOPES = JwtService.SCOPE_AUDIT_WRITE + " " + JwtService.SCOPE_USERS_READ;

    @Bean
    public RequestInterceptor serviceTokenInterceptor(JwtService jwtService) {
        return template -> template.header(HttpHeaders.AUTHORIZATION,
                "Bearer " + jwtService.generateServiceToken(SERVICE_SUBJECT, SCOPES));
    }
}
