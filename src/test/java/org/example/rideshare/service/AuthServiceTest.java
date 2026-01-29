package org.example.rideshare.service;

import org.example.rideshare.dto.RegisterRequest;
import org.example.rideshare.exception.BadRequestException;
import org.example.rideshare.model.User;
import org.example.rideshare.repository.UserRepository;
import org.example.rideshare.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private UserRepository userRepository;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = Mockito.mock(UserRepository.class);
        authService = new AuthService();
        ReflectionTestUtils.setField(authService, "userRepository", userRepository);
        ReflectionTestUtils.setField(authService, "passwordEncoder", new BCryptPasswordEncoder());
        ReflectionTestUtils.setField(authService, "authenticationManager", Mockito.mock(AuthenticationManager.class));
        ReflectionTestUtils.setField(authService, "jwtUtil", new JwtUtil());
    }

    @Test
    void rejectsDisallowedRoleOnRegister() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("mallory");
        req.setPassword("secret123");
        req.setRole("ROLE_ADMIN");

        assertThrows(BadRequestException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }

    @Test
    void savesValidUserRole() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("  alice ");
        req.setPassword("secret123");
        req.setRole("ROLE_USER");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.empty());

        authService.register(req);
        verify(userRepository).save(argThat(u -> "alice".equals(u.getUsername())));
    }

    @Test
    void rejectsShortPasswordsOnRegister() {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("bob");
        req.setPassword("12345");
        req.setRole("ROLE_USER");

        assertThrows(BadRequestException.class, () -> authService.register(req));
        verify(userRepository, never()).save(any());
    }
}
