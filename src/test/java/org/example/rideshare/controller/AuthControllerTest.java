package org.example.rideshare.controller;

import org.example.rideshare.dto.AuthResponse;
import org.example.rideshare.dto.LoginRequest;
import org.example.rideshare.dto.RegisterRequest;
import org.example.rideshare.model.User;
import org.example.rideshare.repository.UserRepository;
import org.example.rideshare.service.AuthService;
import org.example.rideshare.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthControllerTest {

    @Test
    void registerReturns201MessageAndLoginReturnsToken() {
        UserRepository repo = mock(UserRepository.class);
        AuthenticationManager authManager = mock(AuthenticationManager.class);
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret", "test-secret-key-with-at-least-32-bytes");
        ReflectionTestUtils.setField(jwtUtil, "jwtExpiration", 60_000L);

        AuthService service = new AuthService();
        ReflectionTestUtils.setField(service, "userRepository", repo);
        ReflectionTestUtils.setField(service, "passwordEncoder", new BCryptPasswordEncoder());
        ReflectionTestUtils.setField(service, "authenticationManager", authManager);
        ReflectionTestUtils.setField(service, "jwtUtil", jwtUtil);

        when(repo.findByUsername("alice")).thenReturn(Optional.empty())
                .thenReturn(Optional.of(User.builder().username("alice").password("hash").role("ROLE_USER").build()));
        when(authManager.authenticate(any())).thenReturn(new UsernamePasswordAuthenticationToken("alice", "pw"));

        AuthController controller = new AuthController(service);

        RegisterRequest reg = new RegisterRequest();
        reg.setUsername("alice");
        reg.setPassword("secret123");
        reg.setRole("ROLE_USER");
        ResponseEntity<Map<String, String>> regResp = controller.register(reg);
        assertEquals(201, regResp.getStatusCode().value());
        assertEquals("User registered successfully", regResp.getBody().get("message"));

        LoginRequest login = new LoginRequest();
        login.setUsername("alice");
        login.setPassword("secret123");
        ResponseEntity<AuthResponse> loginResp = controller.login(login);
        assertEquals(200, loginResp.getStatusCode().value());
        assertEquals("alice", jwtUtil.extractUsername(loginResp.getBody().getToken()));
    }

    @Test
    void currentUserRequiresAuthentication() {
        AuthController controller = new AuthController();
        assertEquals(401, controller.currentUser(null).getStatusCode().value());
        var auth = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("alice", "pw", java.util.List.of());
        var ok = controller.currentUser(auth);
        assertEquals(200, ok.getStatusCode().value());
        assertEquals("alice", ok.getBody().get("username"));
    }
}
