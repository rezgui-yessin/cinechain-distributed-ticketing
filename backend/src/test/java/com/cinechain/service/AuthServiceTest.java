package com.cinechain.service;

import com.cinechain.dto.auth.RegisterRequest;
import com.cinechain.dto.auth.RefreshTokenRequest;
import com.cinechain.entity.User;
import com.cinechain.enums.Role;
import com.cinechain.exception.UnauthorizedException;
import com.cinechain.repository.UserRepository;
import com.cinechain.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private AuthenticationManager authenticationManager;

    @InjectMocks private AuthService authService;

    @Test
    void register_normalizesEmailBeforeDuplicateCheck() {
        RegisterRequest req = new RegisterRequest();
        req.setFirstName("Jane");
        req.setLastName("Doe");
        req.setEmail("  Jane.Doe@Example.COM ");
        req.setPassword("Password@123");

        when(userRepository.existsByEmail("jane.doe@example.com")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> authService.register(req));
        assertTrue(ex.getMessage().contains("jane.doe@example.com"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void refreshToken_rejectsDisabledUser() {
        User disabledUser = User.builder()
                .id(10L)
                .email("disabled@cinechain.com")
                .role(Role.CUSTOMER)
                .enabled(false)
                .build();

        RefreshTokenRequest req = new RefreshTokenRequest();
        req.setRefreshToken("valid.jwt.token");

        when(jwtService.extractUsername("valid.jwt.token")).thenReturn("disabled@cinechain.com");
        when(userRepository.findByEmail("disabled@cinechain.com")).thenReturn(Optional.of(disabledUser));

        assertThrows(UnauthorizedException.class, () -> authService.refreshToken(req));
    }
}
