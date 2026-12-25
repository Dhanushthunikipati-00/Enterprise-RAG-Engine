package com.dhanush.service;

import com.dhanush.config.JwtConfig;
import com.dhanush.entity.Role;
import com.dhanush.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtConfig jwtConfig;

    private JwtService jwtService;

    private JwtDecoder jwtDecoder;

    private SecretKey secretKey;

    private User user;

    private static final long EXPIRATION = 3600L;

    private static final String ISSUER =
            "https://test.example.com";

    @BeforeEach
    void setUp() {

        jwtConfig = new JwtConfig();

        byte[] keyBytes = new byte[32];

        new SecureRandom().nextBytes(keyBytes);

        String encodedSecret = Base64.getEncoder()
                .encodeToString(keyBytes);

        secretKey = jwtConfig.jwtSecretKey(encodedSecret);

        JwtEncoder jwtEncoder =
                jwtConfig.jwtEncoder(secretKey);

        jwtDecoder = jwtConfig.jwtDecoder(
                secretKey,
                ISSUER
        );

        jwtService = new JwtService(
                jwtEncoder,
                EXPIRATION,
                ISSUER
        );

        user = new User();

        ReflectionTestUtils.setField(user, "id", 1L);

        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPassword("encoded-password");
        user.setRole(Role.USER);
    }

    // Test 1 - Successful JWT generation
    @Test
    void shouldGenerateTokenSuccessfully() {

        String token = jwtService.generateToken(user);

        assertNotNull(token);

        assertFalse(token.isBlank());

        assertEquals(
                3,
                token.split("\\.").length
        );
    }

    // Test 2 - Generated token can be decoded
    @Test
    void shouldDecodeGeneratedToken() {

        String token = jwtService.generateToken(user);

        Jwt decodedToken = assertDoesNotThrow(
                () -> jwtDecoder.decode(token)
        );

        assertNotNull(decodedToken);

        assertEquals(
                token,
                decodedToken.getTokenValue()
        );
    }

    // Test 3 - Correct user ID in subject
    @Test
    void shouldContainCorrectUserId() {

        String token = jwtService.generateToken(user);

        Jwt decodedToken = jwtDecoder.decode(token);

        assertEquals(
                "1",
                decodedToken.getSubject()
        );
    }

    // Test 4 - Correct username claim
    @Test
    void shouldContainCorrectUsername() {

        String token = jwtService.generateToken(user);

        Jwt decodedToken = jwtDecoder.decode(token);

        assertEquals(
                "testuser",
                decodedToken.getClaimAsString("username")
        );
    }

    // Test 5 - Correct user role
    @Test
    void shouldContainCorrectRole() {

        String token = jwtService.generateToken(user);

        Jwt decodedToken = jwtDecoder.decode(token);

        assertEquals(
                "USER",
                decodedToken.getClaimAsString("role")
        );
    }

    // Test 6 - Correct issuer
    @Test
    void shouldContainCorrectIssuer() {

        String token = jwtService.generateToken(user);

        Jwt decodedToken = jwtDecoder.decode(token);

        assertEquals(
                ISSUER,
                decodedToken.getClaimAsString("iss")
        );
    }

    // Test 7 - Correct expiration duration
    @Test
    void shouldContainCorrectExpirationTime() {

        String token = jwtService.generateToken(user);

        Jwt decodedToken = jwtDecoder.decode(token);

        assertNotNull(decodedToken.getIssuedAt());

        assertNotNull(decodedToken.getExpiresAt());

        long duration = Duration.between(
                decodedToken.getIssuedAt(),
                decodedToken.getExpiresAt()
        ).getSeconds();

        assertEquals(EXPIRATION, duration);
    }

    // Test 8 - Sensitive fields must be excluded
    @Test
    void shouldNotContainPasswordOrEmail() {

        String token = jwtService.generateToken(user);

        Jwt decodedToken = jwtDecoder.decode(token);

        assertFalse(
                decodedToken.getClaims()
                        .containsKey("password")
        );

        assertFalse(
                decodedToken.getClaims()
                        .containsKey("email")
        );
    }

    // Test 9 - Reject unexpected issuer
    @Test
    void shouldRejectUnexpectedIssuer() {

        String token = jwtService.generateToken(user);

        JwtDecoder differentIssuerDecoder =
                jwtConfig.jwtDecoder(
                        secretKey,
                        "https://other.example.com"
                );

        assertThrows(
                JwtException.class,
                () -> differentIssuerDecoder.decode(token)
        );
    }

    // Test 10 - Reject undersized JWT secret
    @Test
    void shouldRejectShortSecretKey() {

        byte[] shortKey = new byte[16];

        String encodedSecret = Base64.getEncoder()
                .encodeToString(shortKey);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> jwtConfig.jwtSecretKey(encodedSecret)
                );

        assertEquals(
                "JWT secret must contain at least 32 bytes",
                exception.getMessage()
        );
    }
}