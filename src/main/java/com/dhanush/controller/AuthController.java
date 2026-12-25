package com.dhanush.controller;

import com.dhanush.dto.AuthResponse;
import com.dhanush.dto.LoginRequest;
import com.dhanush.dto.RegisterRequest;
import com.dhanush.entity.User;
import com.dhanush.repository.UserRepository;
import com.dhanush.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String COOKIE_NAME =
            "RAG_ACCESS_TOKEN";

    private final AuthService authService;

    private final UserRepository userRepository;

    private final JwtDecoder jwtDecoder;

    private final boolean secureCookie;

    private final long expiration;

    public AuthController(
            AuthService authService,
            UserRepository userRepository,
            JwtDecoder jwtDecoder,
            @Value("${app.cookie.secure:true}")
            boolean secureCookie,
            @Value("${app.jwt.expiration}")
            long expiration) {

        this.authService = authService;
        this.userRepository = userRepository;
        this.jwtDecoder = jwtDecoder;
        this.secureCookie = secureCookie;
        this.expiration = expiration;
    }

    // CSRF token
    @GetMapping("/csrf")
    public ResponseEntity<?> csrf(CsrfToken csrfToken) {

        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(Map.of(
                        "token", csrfToken.getToken(),
                        "headerName", csrfToken.getHeaderName()
                ));
    }

    // User registration
    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request) {

        try {

            Map<String, Object> response =
                    authService.register(request);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error", e.getMessage()
                    ));

        } catch (DataIntegrityViolationException e) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "error",
                            "Account could not be created"
                    ));
        }
    }

    // User login
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request) {

        try {

            AuthResponse response =
                    authService.login(request);

            Jwt jwt = jwtDecoder.decode(response.token());

            ResponseCookie cookie = createAuthCookie(
                    response.token(),
                    expiration
            );

            return ResponseEntity.ok()
                    .header(
                            HttpHeaders.SET_COOKIE,
                            cookie.toString()
                    )
                    .header(
                            HttpHeaders.CACHE_CONTROL,
                            "no-store"
                    )
                    .body(Map.of(
                            "userId", jwt.getSubject(),
                            "username", response.username(),
                            "email", response.email(),
                            "role", response.role(),
                            "expiresAt",
                            jwt.getExpiresAt().toEpochMilli()
                    ));

        } catch (BadCredentialsException e) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error",
                            "Invalid username or password"
                    ));
        }
    }

    // Restore authenticated user
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId;

        try {

            userId = Long.valueOf(jwt.getSubject());

        } catch (NumberFormatException e) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "Invalid user"
                    ));
        }

        User user = userRepository.findById(userId)
                .orElse(null);

        if (user == null) {

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "User no longer exists"
                    ));
        }

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )
                .body(Map.of(
                        "userId", jwt.getSubject(),
                        "username", user.getUsername(),
                        "email", user.getEmail(),
                        "role", user.getRole().name(),
                        "expiresAt",
                        jwt.getExpiresAt().toEpochMilli()
                ));
    }

    // Logout
    @PostMapping("/logout")
    public ResponseEntity<?> logout() {

        ResponseCookie cookie = createAuthCookie("", 0);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookie.toString()
                )
                .header(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                )
                .body(Map.of(
                        "message", "Logged out successfully"
                ));
    }

    // Admin endpoint
    @GetMapping("/admin")
    public ResponseEntity<?> adminAccess() {

        return ResponseEntity.ok(Map.of(
                "message", "Admin access granted"
        ));
    }

    // Authentication cookie configuration
    private ResponseCookie createAuthCookie(
            String token,
            long maxAge) {

        return ResponseCookie
                .from(COOKIE_NAME, token)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path("/api")
                .maxAge(Duration.ofSeconds(maxAge))
                .build();
    }
}