package com.bo.knowledge.config;

import com.bo.common.security.ResourceServerSecurityAutoConfiguration;
import com.bo.common.security.jwt.JwtService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableConfigurationProperties(KnowledgeProperties.class)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        ResourceServerSecurityAutoConfiguration.applyJwtDefaults(http, jwtService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(ResourceServerSecurityAutoConfiguration.PUBLIC_PATHS).permitAll()
                        // only a supervisor can add documents to the knowledge base
                        .requestMatchers(HttpMethod.POST, "/api/documents").hasRole("SUPERVISOR")
                        // the knowledge base screen (list + debug search) is for supervisors only;
                        // the copilot searches through /internal/retrieval/search, not this path
                        .requestMatchers("/api/documents", "/api/documents/**").hasRole("SUPERVISOR")
                        .anyRequest().authenticated());
        return http.build();
    }
}
