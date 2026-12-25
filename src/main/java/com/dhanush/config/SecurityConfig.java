package com.dhanush.config;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // Public authentication endpoints
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login"
                        ).permitAll()

                        // Authenticated user profile
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/me"
                        ).authenticated()

                        // Admin access
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/admin"
                        ).hasRole("ADMIN")

                        // Document upload
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/documents/upload"
                        ).hasAnyRole("USER", "ADMIN")

                        // Retrieve uploaded documents
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/documents"
                        ).hasAnyRole("USER", "ADMIN")

                        // Semantic search
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/search"
                        ).hasAnyRole("USER", "ADMIN")

                        // RAG AI Assistant
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/rag/ask"
                        ).hasAnyRole("USER", "ADMIN")

                        // Delete uploaded document
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/documents/{documentId}"
                        ).hasAnyRole("USER", "ADMIN")
                        // Deny all unmatched requests
                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )));

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter
    jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter);

        return authenticationConverter;
    }
}