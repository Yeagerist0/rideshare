package org.example.rideshare.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret", "test-secret-key-with-at-least-32-bytes");
        ReflectionTestUtils.setField(jwtUtil, "jwtExpiration", 60_000L);
    }

    @Test
    void generatesAndValidatesToken() {
        String token = jwtUtil.generateToken("alice", "ROLE_USER");
        UserDetails user = new User("alice", "pw", List.of());

        assertEquals("alice", jwtUtil.extractUsername(token));
        assertEquals("ROLE_USER", jwtUtil.extractRole(token));
        assertTrue(jwtUtil.isTokenValid(token, user));
    }

    @Test
    void rejectsMalformedOrExpiredTokensWithoutThrowing() {
        UserDetails user = new User("alice", "pw", List.of());
        assertFalse(jwtUtil.isTokenValid("not.a.jwt", user));

        ReflectionTestUtils.setField(jwtUtil, "jwtExpiration", -1_000L);
        String expired = jwtUtil.generateToken("alice", "ROLE_USER");
        assertFalse(jwtUtil.isTokenValid(expired, user));
        assertFalse(jwtUtil.isTokenValid("", user));
        assertFalse(jwtUtil.isTokenValid(null, user));
        assertFalse(jwtUtil.isTokenValid(expired, null));
    }

    @Test
    void extractUsernameSafeHandlesValidAndTamperedTokens() {
        String tok = jwtUtil.generateToken("alice", "ROLE_USER");
        assertEquals("alice", jwtUtil.extractUsernameSafe(tok));
        assertNull(jwtUtil.extractUsernameSafe(tok + "tamper"));
        assertNull(jwtUtil.extractUsernameSafe("  "));
    }
}
