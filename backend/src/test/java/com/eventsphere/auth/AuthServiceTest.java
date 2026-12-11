package com.eventsphere.auth;

import com.eventsphere.exception.ApiException;
import com.eventsphere.security.JwtService;
import com.eventsphere.security.SessionSecurityService;
import com.eventsphere.user.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private UserSessionRepository sessionRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private SessionSecurityService sessionSecurityService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        jwtService = new JwtService(
                "Y2hhbmdlLXRoaXMtaW4tcHJvZHVjdGlvbi10by1hLTI1Ni1iaXQtc2VjcmV0LWtleS1mb3ItZXZlbnRzcGhlcmU=",
                900000L
        );
        authService = new AuthService(
                userRepository, roleRepository, sessionRepository, refreshTokenRepository,
                passwordEncoder, jwtService, sessionSecurityService,
                604800000L, 2592000000L, 8L, 5, 15
        );
    }

    @Test
    void register_success_normalizesEmailAndHashesPassword() {
        when(userRepository.existsByEmailIgnoreCase("rohan@example.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.CUSTOMER)).thenReturn(Optional.of(new Role(RoleName.CUSTOMER)));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var req = new AuthDtos.RegisterRequest(
                "Rohan Verma", "  Rohan@Example.com ", "+919876543210",
                "StrongPass@1", "StrongPass@1", true
        );
        var res = authService.register(req);

        assertEquals("rohan@example.com", res.email());
        assertTrue(res.roles().contains("CUSTOMER"));
        verify(userRepository).save(argThat(u -> !u.getPasswordHash().equals("StrongPass@1")));
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        var req = new AuthDtos.RegisterRequest(
                "Dup User", "dup@example.com", "+919876543210",
                "StrongPass@1", "StrongPass@1", true
        );
        ApiException ex = assertThrows(ApiException.class, () -> authService.register(req));
        assertEquals("EMAIL_ALREADY_EXISTS", ex.getErrorCode());
    }

    @Test
    void refresh_reuseDetected_revokesFamilyAndSession() {
        UserSession session = new UserSession();
        session.setId(UUID.randomUUID());
        session.setActive(true);

        RefreshToken usedToken = new RefreshToken();
        usedToken.setUsed(true);
        usedToken.setFamilyId(UUID.randomUUID());
        usedToken.setSession(session);
        usedToken.setExpiresAt(Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(usedToken));

        ApiException ex = assertThrows(ApiException.class, () -> authService.refresh("some-raw-token"));
        assertEquals("TOKEN_REUSE_DETECTED", ex.getErrorCode());
        verify(refreshTokenRepository).revokeAllByFamilyId(usedToken.getFamilyId());
        verify(sessionSecurityService).revokeSession(session, "REFRESH_TOKEN_REUSE_DETECTED");
    }
}
