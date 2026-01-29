package org.example.rideshare.service;

import org.example.rideshare.dto.LoginRequest;
import org.example.rideshare.dto.RegisterRequest;
import org.example.rideshare.exception.BadRequestException;
import org.example.rideshare.model.User;
import org.example.rideshare.repository.UserRepository;
import org.example.rideshare.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private AuthenticationManager authenticationManager;
    @Autowired
    private JwtUtil jwtUtil;

    public void register(RegisterRequest request) {
        if (request == null || request.getUsername() == null || request.getPassword() == null) {
            throw new BadRequestException("Username and password are required");
        }
        String username = request.getUsername().trim();
        if (username.length() < 3) {
            throw new BadRequestException("Username must be at least 3 characters");
        }
        if (request.getPassword().isBlank() || request.getPassword().length() < 6) {
            throw new BadRequestException("Password must be at least 6 characters");
        }
        String role = request.getRole();
        if (!"ROLE_USER".equals(role) && !"ROLE_DRIVER".equals(role)) {
            throw new BadRequestException("Role must be ROLE_USER or ROLE_DRIVER");
        }
        if (userRepository.findByUsername(username).isPresent()) {
            throw new BadRequestException("Username already taken");
        }
        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .build();
        userRepository.save(user);
    }

    public String login(LoginRequest request) {
        if (request == null || request.getUsername() == null || request.getPassword() == null) {
            throw new BadRequestException("Invalid credentials");
        }
        String username = request.getUsername().trim();
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, request.getPassword()));
        } catch (Exception e) {
            throw new BadRequestException("Invalid credentials");
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));
        return jwtUtil.generateToken(user.getUsername(), user.getRole());
    }
}
