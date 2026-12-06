package com.bo.auth.config;

import com.bo.common.security.ResourceServerSecurityAutoConfiguration;
import com.bo.common.security.jwt.JwtService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class AuthSecurityConfig {

    @Bean
    public SecurityFilterChain authFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        ResourceServerSecurityAutoConfiguration
                .applyJwtDefaults(http, jwtService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/internal/**").denyAll()
                        .requestMatchers(ResourceServerSecurityAutoConfiguration.PUBLIC_PATHS).permitAll()
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/api/auth/register").hasRole("SUPERVISOR")
                        .requestMatchers(HttpMethod.GET, "/api/users/checkers")
                                .hasAuthority("SCOPE_" + JwtService.SCOPE_USERS_READ)
                        .requestMatchers("/api/users", "/api/users/**").hasRole("SUPERVISOR")
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
