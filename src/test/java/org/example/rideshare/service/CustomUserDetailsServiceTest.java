package org.example.rideshare.service;

import org.example.rideshare.model.User;
import org.example.rideshare.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomUserDetailsServiceTest {

    @Test
    void loadUserByUsernameRejectsBlankAndMissingUsers() {
        UserRepository repo = mock(UserRepository.class);
        CustomUserDetailsService service = new CustomUserDetailsService(repo);

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("   "));
        when(repo.findByUsername("missing")).thenReturn(Optional.empty());
        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("missing"));
    }

    @Test
    void loadUserByUsernameTrimsInputAndMapsRoleAuthority() {
        UserRepository repo = mock(UserRepository.class);
        User driver = User.builder()
                .username("alice")
                .password("hashed")
                .role("ROLE_DRIVER")
                .build();
        when(repo.findByUsername("alice")).thenReturn(Optional.of(driver));

        CustomUserDetailsService service = new CustomUserDetailsService(repo);
        UserDetails details = service.loadUserByUsername("  alice ");

        assertEquals("alice", details.getUsername());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> "ROLE_DRIVER".equals(a.getAuthority())));
    }
}
