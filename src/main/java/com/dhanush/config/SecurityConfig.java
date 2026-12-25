package com.dhanush.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String COOKIE_NAME = "RAG_ACCESS_TOKEN";

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtDecoder jwtDecoder,
            @Value("${app.cookie.secure:true}")
            boolean secureCookie) throws Exception {

        // CSRF protection
        CookieCsrfTokenRepository csrfRepository =
                new CookieCsrfTokenRepository();

        csrfRepository.setCookieCustomizer(cookie -> cookie
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path("/api")
        );

        // JWT authentication provider
        JwtAuthenticationProvider authenticationProvider =
                new JwtAuthenticationProvider(jwtDecoder);

        authenticationProvider.setJwtAuthenticationConverter(
                jwtAuthenticationConverter()
        );

        ProviderManager authenticationManager =
                new ProviderManager(authenticationProvider);

        BearerTokenAuthenticationFilter authenticationFilter =
                new BearerTokenAuthenticationFilter(
                        authenticationManager
                );

        authenticationFilter.setBearerTokenResolver(
                this::resolveToken
        );

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepository)
                )

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .logout(logout -> logout.disable())

                .requestCache(cache -> cache.disable())

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                new BearerTokenAuthenticationEntryPoint()
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // Public CSRF endpoint
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/csrf"
                        ).permitAll()

                        // Public authentication endpoints
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/logout"
                        ).permitAll()

                        // Current user
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/me"
                        ).authenticated()

                        // Admin endpoint
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/auth/admin"
                        ).hasRole("ADMIN")

                        // Document upload
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/documents/upload"
                        ).hasAnyRole("USER", "ADMIN")

                        // Document listing
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/documents"
                        ).hasAnyRole("USER", "ADMIN")

                        // Semantic search
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/search"
                        ).hasAnyRole("USER", "ADMIN")

                        // RAG assistant
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/rag/ask"
                        ).hasAnyRole("USER", "ADMIN")

                        // Document deletion
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/documents/{documentId}"
                        ).hasAnyRole("USER", "ADMIN")

                        .anyRequest().denyAll()
                )

                .addFilterBefore(
                        authenticationFilter,
                        AnonymousAuthenticationFilter.class
                );

        return http.build();
    }

    private String resolveToken(HttpServletRequest request) {

        String path = request.getServletPath();

        // Allow authentication even when an old cookie has expired
        if (path.equals("/api/auth/login")
                || path.equals("/api/auth/register")
                || path.equals("/api/auth/logout")
                || path.equals("/api/auth/csrf")) {

            return null;
        }

        // Support existing Authorization headers
        DefaultBearerTokenResolver headerResolver =
                new DefaultBearerTokenResolver();

        String headerToken = headerResolver.resolve(request);

        if (headerToken != null) {
            return headerToken;
        }

        // Read JWT from HttpOnly cookie
        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {

            if (COOKIE_NAME.equals(cookie.getName())
                    && !cookie.getValue().isBlank()) {

                return cookie.getValue();
            }
        }

        return null;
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
                authoritiesConverter
        );

        return authenticationConverter;
    }
}