package com.bo.common.security;

import com.bo.common.security.jwt.JwtAuthenticationFilter;
import com.bo.common.security.jwt.JwtAutoConfiguration;
import com.bo.common.security.jwt.JwtService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderNotFoundException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Default security for every business service: stateless, JWT validated by common-lib's
 * {@link JwtService} (jjwt, shared HS256 secret), "role" claim mapped to ROLE_*,
 * CHECKER inherits MAKER (SUPERVISOR inherits nothing), @PreAuthorize enabled.
 * A service can replace the chain by defining its own SecurityFilterChain bean; it should call
 * {@link #applyJwtDefaults(HttpSecurity, JwtService)} and then add its own path rules.
 */
@AutoConfiguration(
        after = JwtAutoConfiguration.class,
        before = {SecurityAutoConfiguration.class, UserDetailsServiceAutoConfiguration.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(HttpSecurity.class)
@EnableMethodSecurity
public class ResourceServerSecurityAutoConfiguration {

    public static final String[] PUBLIC_PATHS = {
            "/actuator/health/**",
            "/actuator/info",
            "/api/*/ping/**",
            "/error",
            "/internal/**"   // service-to-service only: the gateway never routes /internal/**
    };

    /** Stateless, no CSRF/form/basic login, JWT filter, and 401 (not 403) when not logged in. */
    public static HttpSecurity applyJwtDefaults(HttpSecurity http, JwtService jwtService) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
    }

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain resourceServerFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        applyJwtDefaults(http, jwtService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_PATHS).permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }

    /**
     * Users only log in through auth-service's /login and arrive here with a JWT, so there is no
     * username/password authentication. This bean also stops Spring Boot from creating its default
     * in-memory user (and printing a generated password).
     */
    @Bean
    @ConditionalOnMissingBean
    public AuthenticationManager jwtOnlyAuthenticationManager() {
        return authentication -> {
            throw new ProviderNotFoundException("Only JWT bearer authentication is supported");
        };
    }

    @Bean
    @ConditionalOnMissingBean
    public RoleHierarchy roleHierarchy() {
        return RoleHierarchyImpl.fromHierarchy("ROLE_CHECKER > ROLE_MAKER");
    }
}
