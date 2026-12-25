package com.dhanush.service;

import com.dhanush.dto.AuthResponse;
import com.dhanush.dto.LoginRequest;
import com.dhanush.dto.RegisterRequest;
import com.dhanush.entity.Role;
import com.dhanush.entity.User;
import com.dhanush.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {

        when(passwordEncoder.encode("dummy-password"))
                .thenReturn("dummy-hash");

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                jwtService
        );
    }

    private User createTestUser() {

        User user = new User();

        ReflectionTestUtils.setField(user, "id", 1L);

        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPassword("encoded-password");
        user.setRole(Role.USER);

        return user;
    }

    // Test 1 - Successful registration
    @Test
    void shouldRegisterUserSuccessfully() {

        RegisterRequest request = new RegisterRequest(
                "testuser",
                "test@example.com",
                "Password123"
        );

        when(userRepository.existsByUsername("testuser"))
                .thenReturn(false);

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {

                    User user = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            user, "id", 1L);

                    return user;
                });

        Map<String, Object> response =
                authService.register(request);

        assertEquals(
                "User registered successfully",
                response.get("message")
        );

        assertEquals(1L, response.get("id"));
        assertEquals("testuser", response.get("username"));
        assertEquals("test@example.com", response.get("email"));
        assertEquals("USER", response.get("role"));

        assertFalse(response.containsKey("password"));

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals(
                "encoded-password",
                savedUser.getPassword()
        );

        assertEquals(Role.USER, savedUser.getRole());
    }

    // Test 2 - Duplicate username
    @Test
    void shouldRejectDuplicateUsername() {

        RegisterRequest request = new RegisterRequest(
                "testuser",
                "new@example.com",
                "Password123"
        );

        when(userRepository.existsByUsername("testuser"))
                .thenReturn(true);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> authService.register(request)
                );

        assertEquals(
                "Username already exists",
                exception.getMessage()
        );

        verify(userRepository, never())
                .save(any(User.class));
    }

    // Test 3 - Duplicate email
    @Test
    void shouldRejectDuplicateEmail() {

        RegisterRequest request = new RegisterRequest(
                "newuser",
                "test@example.com",
                "Password123"
        );

        when(userRepository.existsByUsername("newuser"))
                .thenReturn(false);

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(true);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> authService.register(request)
                );

        assertEquals(
                "Email already exists",
                exception.getMessage()
        );

        verify(userRepository, never())
                .save(any(User.class));
    }

    // Test 4 - Username shorter than three characters
    @Test
    void shouldRejectShortUsername() {

        RegisterRequest request = new RegisterRequest(
                " ab ",
                "test@example.com",
                "Password123"
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> authService.register(request)
                );

        assertEquals(
                "Username must contain at least 3 characters",
                exception.getMessage()
        );

        verifyNoInteractions(userRepository);
    }

    // Test 5 - Password exceeds 72 UTF-8 bytes
    @Test
    void shouldRejectOversizedRegistrationPassword() {

        String longPassword = "é".repeat(37);

        RegisterRequest request = new RegisterRequest(
                "testuser",
                "test@example.com",
                longPassword
        );

        when(userRepository.existsByUsername("testuser"))
                .thenReturn(false);

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> authService.register(request)
                );

        assertEquals(
                "Password cannot exceed 72 bytes",
                exception.getMessage()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verify(passwordEncoder, never())
                .encode(longPassword);
    }

    // Test 6 - Username and email normalization
    @Test
    void shouldNormalizeUsernameAndEmail() {

        RegisterRequest request = new RegisterRequest(
                "  TestUser  ",
                "  TEST@EXAMPLE.COM  ",
                "Password123"
        );

        when(userRepository.existsByUsername("testuser"))
                .thenReturn(false);

        when(userRepository.existsByEmail("test@example.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {

                    User user = invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            user, "id", 1L);

                    return user;
                });

        Map<String, Object> response =
                authService.register(request);

        assertEquals(
                "testuser",
                response.get("username")
        );

        assertEquals(
                "test@example.com",
                response.get("email")
        );

        verify(userRepository)
                .existsByUsername("testuser");

        verify(userRepository)
                .existsByEmail("test@example.com");
    }

    // Test 7 - Successful login
    @Test
    void shouldLoginSuccessfully() {

        User user = createTestUser();

        LoginRequest request = new LoginRequest(
                "  TestUser  ",
                "Password123"
        );

        when(userRepository.findByUsername("testuser"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "Password123",
                "encoded-password"))
                .thenReturn(true);

        when(jwtService.generateToken(user))
                .thenReturn("mock-jwt-token");

        AuthResponse response =
                authService.login(request);

        assertNotNull(response);

        assertEquals("mock-jwt-token", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals("testuser", response.username());
        assertEquals("test@example.com", response.email());
        assertEquals("USER", response.role());

        verify(jwtService).generateToken(user);
    }

    // Test 8 - Incorrect password
    @Test
    void shouldRejectIncorrectPassword() {

        User user = createTestUser();

        LoginRequest request = new LoginRequest(
                "testuser",
                "WrongPassword"
        );

        when(userRepository.findByUsername("testuser"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "WrongPassword",
                "encoded-password"))
                .thenReturn(false);

        BadCredentialsException exception =
                assertThrows(
                        BadCredentialsException.class,
                        () -> authService.login(request)
                );

        assertEquals(
                "Invalid username or password",
                exception.getMessage()
        );

        verifyNoInteractions(jwtService);
    }

    // Test 9 - Unknown username
    @Test
    void shouldRejectUnknownUsername() {

        LoginRequest request = new LoginRequest(
                "unknownuser",
                "Password123"
        );

        when(userRepository.findByUsername("unknownuser"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.matches(
                "Password123",
                "dummy-hash"))
                .thenReturn(false);

        BadCredentialsException exception =
                assertThrows(
                        BadCredentialsException.class,
                        () -> authService.login(request)
                );

        assertEquals(
                "Invalid username or password",
                exception.getMessage()
        );

        verify(passwordEncoder).matches(
                "Password123",
                "dummy-hash"
        );

        verifyNoInteractions(jwtService);
    }

    // Test 10 - Oversized login password
    @Test
    void shouldRejectOversizedLoginPassword() {

        String longPassword = "a".repeat(73);

        LoginRequest request = new LoginRequest(
                "testuser",
                longPassword
        );

        BadCredentialsException exception =
                assertThrows(
                        BadCredentialsException.class,
                        () -> authService.login(request)
                );

        assertEquals(
                "Invalid username or password",
                exception.getMessage()
        );

        verifyNoInteractions(userRepository);

        verifyNoInteractions(jwtService);

        verify(passwordEncoder, never())
                .matches(anyString(), anyString());
    }
}