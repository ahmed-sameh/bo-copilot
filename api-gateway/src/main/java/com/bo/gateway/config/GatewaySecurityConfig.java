package com.bo.gateway.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;
import org.springframework.web.server.WebFilter;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * First security gate: rejects requests without a valid JWT (401) before they reach any service.
 * Role checks (e.g. only SUPERVISOR can approve) stay inside each service.
 *
 * The gateway is reactive and cannot use common-lib, so it validates tokens here with jjwt,
 * using the same app.jwt.secret / app.jwt.issuer as common-lib's JwtService (HS256).
 */
@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    private static final String BEARER = "Bearer ";

    @Bean
    public SecurityWebFilterChain gatewayFilterChain(ServerHttpSecurity http, JwtParser jwtParser) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .cors(cors -> {})
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusServerEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterAt(jwtFilter(jwtParser), SecurityWebFiltersOrder.AUTHENTICATION)
                .authorizeExchange(ex -> ex
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/api/auth/**").permitAll()          // login, register
                        .pathMatchers("/api/*/ping/**").permitAll()        // wiring checks
                        .pathMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .pathMatchers("/internal/**", "/api/*/internal/**").denyAll()  // never exposed outside
                        .anyExchange().authenticated())
                .build();
    }

    @Bean
    public JwtParser jwtParser(
            @Value("${app.jwt.secret:local-dev-only-change-me-bo-copilot-jwt-secret-0123456789}") String secret,
            @Value("${app.jwt.issuer:bo-copilot-auth}") String issuer) {
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .requireIssuer(issuer)
                .build();
    }

    /** No username/password login at the gateway; also stops Boot's default in-memory user. */
    @Bean
    public ReactiveAuthenticationManager jwtOnlyAuthenticationManager() {
        return authentication -> Mono.error(new BadCredentialsException("Only JWT bearer authentication is supported"));
    }

    /** Valid Bearer token -> authenticated request; missing/invalid token -> anonymous (401 on protected paths). */
    private WebFilter jwtFilter(JwtParser jwtParser) {
        return (exchange, chain) -> {
            String header = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (header == null || !header.startsWith(BEARER)) {
                return chain.filter(exchange);
            }
            Claims claims;
            try {
                claims = jwtParser.parseSignedClaims(header.substring(BEARER.length()).trim()).getPayload();
            } catch (JwtException | IllegalArgumentException e) {
                return chain.filter(exchange);
            }
            String role = claims.get("role", String.class);   // each user has exactly one role
            var authorities = role == null ? List.<SimpleGrantedAuthority>of() : List.of(new SimpleGrantedAuthority("ROLE_" + role));
            var authentication = new UsernamePasswordAuthenticationToken(claims.getSubject(), null, authorities);
            return chain.filter(exchange)
                    .contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));

        };
    }
}
