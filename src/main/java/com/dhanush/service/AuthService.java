
package com.dhanush.service;

import com.dhanush.dto.AuthResponse;
import com.dhanush.dto.LoginRequest;
import com.dhanush.dto.RegisterRequest;
import com.dhanush.entity.Role;
import com.dhanush.entity.User;
import com.dhanush.repository.UserRepository;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String dummyPasswordHash;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;

        this.dummyPasswordHash =
                passwordEncoder.encode("dummy-password");
    }

    @Transactional
    public Map<String, Object> register(RegisterRequest request) {

        String username = request.username()
                .trim()
                .toLowerCase(Locale.ROOT);

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (username.length() < 3) {
            throw new IllegalArgumentException(
                    "Username must contain at least 3 characters");
        }

        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException(
                    "Username already exists");
        }

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Email already exists");
        }

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Password cannot exceed 72 bytes");
        }

        User user = new User();

        user.setUsername(username);
        user.setEmail(email);

        user.setPassword(
                passwordEncoder.encode(request.password()));

        user.setRole(Role.USER);

        User savedUser = userRepository.save(user);

        return Map.of(
                "message", "User registered successfully",
                "id", savedUser.getId(),
                "username", savedUser.getUsername(),
                "email", savedUser.getEmail(),
                "role", savedUser.getRole().name()
        );
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String username = request.username()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BadCredentialsException(
                    "Invalid username or password");
        }

        User user = userRepository
                .findByUsername(username)
                .orElse(null);

        String passwordHash = user == null
                ? dummyPasswordHash
                : user.getPassword();

        boolean passwordMatches = passwordEncoder.matches(
                request.password(),
                passwordHash
        );

        if (user == null || !passwordMatches) {

            throw new BadCredentialsException(
                    "Invalid username or password");
        }

        String token = jwtService.generateToken(user);

        return new AuthResponse(
                token,
                "Bearer",
                user.getUsername(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}
