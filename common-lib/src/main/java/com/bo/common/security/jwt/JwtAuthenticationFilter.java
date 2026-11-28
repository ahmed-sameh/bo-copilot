package com.bo.common.security.jwt;

import com.bo.common.security.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads "Authorization: Bearer &lt;token&gt;", validates it with {@link JwtService} and puts the
 * user (role mapped to ROLE_*) in the SecurityContext. A missing or invalid token leaves the
 * request anonymous, so protected paths answer 401.
 *
 * Not a Spring bean on purpose: it is added to the security chain only, never to the servlet chain.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private static final String BEARER = "Bearer ";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER)) {
            try {
                String token = header.substring(BEARER.length()).trim();
                Claims claims = jwtService.decode(token);
                List<GrantedAuthority> authorities = new ArrayList<>();

                String role = claims.get(JwtService.CLAIM_ROLE, String.class);
                Object principal;
                if (role != null) {
                    Role parsedRole = Role.valueOf(role);
                    principal = jwtService.parseUser(token);
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + parsedRole.name()));
                } else {
                    principal = claims.getSubject();
                }

                String scope = claims.get(JwtService.CLAIM_SCOPE, String.class);
                if (scope != null && !scope.isBlank()) {
                    for (String s : scope.trim().split("\\s+")) {
                        authorities.add(new SimpleGrantedAuthority("SCOPE_" + s));
                    }
                }
                var authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException e) {
                log.debug("Rejected JWT: {}", e.getMessage());
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
