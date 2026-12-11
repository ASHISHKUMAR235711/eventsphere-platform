package com.eventsphere.auth;

import com.eventsphere.exception.ApiException;
import com.eventsphere.security.JwtService;
import com.eventsphere.security.SessionSecurityService;
import com.eventsphere.user.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserSessionRepository sessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SessionSecurityService sessionSecurityService;
    private final long refreshExpirationMs;
    private final long rememberMeRefreshExpirationMs;
    private final long absoluteSessionHours;
    private final int maxFailedAttempts;
    private final int lockDurationMinutes;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserSessionRepository sessionRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            SessionSecurityService sessionSecurityService,
            @Value("${eventsphere.security.jwt.refresh-expiration-ms}") long refreshExpirationMs,
            @Value("${eventsphere.security.jwt.remember-me-refresh-expiration-ms}") long rememberMeRefreshExpirationMs,
            @Value("${eventsphere.security.session.absolute-hours:8}") long absoluteSessionHours,
            @Value("${eventsphere.security.lockout.max-failed-attempts:5}") int maxFailedAttempts,
            @Value("${eventsphere.security.lockout.lock-duration-minutes:15}") int lockDurationMinutes
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.sessionRepository = sessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.sessionSecurityService = sessionSecurityService;
        this.refreshExpirationMs = refreshExpirationMs;
        this.rememberMeRefreshExpirationMs = rememberMeRefreshExpirationMs;
        this.absoluteSessionHours = absoluteSessionHours;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockDurationMinutes = lockDurationMinutes;
    }

    public record LoginOutcome(AuthDtos.AuthResponse response, String rawRefreshToken, long refreshMaxAgeSeconds) {}

    @Transactional
    public AuthDtos.UserSummary register(AuthDtos.RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD_MISMATCH", "Passwords do not match");
        }
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "An account with this email already exists");
        }

        Role customerRole = roleRepository.findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "ROLE_MISSING", "Default role not configured"));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhoneNumber(request.phoneNumber().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setEmailVerified(false);
        user.setVerificationToken(UUID.randomUUID().toString());
        user.setVerificationTokenExpiresAt(Instant.now().plus(Duration.ofHours(24)));
        user.setReferralCode("EVT" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        user.getRoles().add(customerRole);

        User saved = userRepository.save(user);
        return toUserSummary(saved);
    }

    @Transactional
    public LoginOutcome login(AuthDtos.LoginRequest request, String ipAddress, String userAgent) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password"));

        if (user.getStatus() == UserStatus.SUSPENDED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED", "Your account has been suspended");
        }

        if (user.getLockedUntil() != null && Instant.now().isBefore(user.getLockedUntil())) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED", "Account temporarily locked due to repeated failed login attempts");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= maxFailedAttempts) {
                user.setLockedUntil(Instant.now().plus(Duration.ofMinutes(lockDurationMinutes)));
            }
            userRepository.save(user);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        UserSession session = new UserSession();
        session.setUser(user);
        session.setIpAddress(ipAddress);
        session.setUserAgent(userAgent);
        session.setDeviceInfo(parseDeviceInfo(userAgent));
        session.setRememberMe(request.rememberMe());
        session.setExpiresAt(Instant.now().plus(Duration.ofHours(absoluteSessionHours)));
        sessionRepository.save(session);

        long refreshMs = request.rememberMe() ? rememberMeRefreshExpirationMs : refreshExpirationMs;
        String rawRefreshToken = generateOpaqueToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setTokenHash(sha256(rawRefreshToken));
        refreshToken.setFamilyId(UUID.randomUUID());
        refreshToken.setSession(session);
        refreshToken.setUser(user);
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshMs));
        refreshTokenRepository.save(refreshToken);

        String accessToken = jwtService.generateAccessToken(user, session.getId());
        AuthDtos.AuthResponse response = new AuthDtos.AuthResponse(
                accessToken, jwtService.getAccessExpirationMs(), session.getId(), toUserSummary(user)
        );
        return new LoginOutcome(response, rawRefreshToken, refreshMs / 1000);
    }

    @Transactional
    public LoginOutcome refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "MISSING_REFRESH_TOKEN", "Refresh token is missing");
        }

        RefreshToken existing = refreshTokenRepository.findByTokenHash(sha256(rawRefreshToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Invalid refresh token"));

        if (existing.isUsed() || existing.isRevoked()) {
            // Token reuse detected -> revoke entire token family and session
            refreshTokenRepository.revokeAllByFamilyId(existing.getFamilyId());
            sessionSecurityService.revokeSession(existing.getSession(), "REFRESH_TOKEN_REUSE_DETECTED");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "TOKEN_REUSE_DETECTED", "Security alert: refresh token reuse detected");
        }

        if (Instant.now().isAfter(existing.getExpiresAt()) || !existing.getSession().isActive()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED", "Session or refresh token has expired");
        }

        existing.setUsed(true);
        refreshTokenRepository.save(existing);

        User user = existing.getUser();
        UserSession session = existing.getSession();
        long refreshMs = session.isRememberMe() ? rememberMeRefreshExpirationMs : refreshExpirationMs;

        String newRawRefresh = generateOpaqueToken();
        RefreshToken rotated = new RefreshToken();
        rotated.setTokenHash(sha256(newRawRefresh));
        rotated.setFamilyId(existing.getFamilyId());
        rotated.setSession(session);
        rotated.setUser(user);
        rotated.setExpiresAt(Instant.now().plusMillis(refreshMs));
        refreshTokenRepository.save(rotated);

        String accessToken = jwtService.generateAccessToken(user, session.getId());
        AuthDtos.AuthResponse response = new AuthDtos.AuthResponse(
                accessToken, jwtService.getAccessExpirationMs(), session.getId(), toUserSummary(user)
        );
        return new LoginOutcome(response, newRawRefresh, refreshMs / 1000);
    }

    @Transactional
    public void logout(UUID sessionId) {
        sessionRepository.findById(sessionId).ifPresent(s -> sessionSecurityService.revokeSession(s, "USER_LOGOUT"));
    }

    @Transactional
    public void logoutAll(Long userId) {
        List<UserSession> activeSessions = sessionRepository.findByUserIdAndActiveTrue(userId);
        for (UserSession s : activeSessions) {
            sessionSecurityService.revokeSession(s, "LOGOUT_ALL_DEVICES");
        }
    }

    @Transactional(readOnly = true)
    public List<AuthDtos.SessionDto> getActiveSessions(Long userId, UUID currentSessionId) {
        return sessionRepository.findByUserIdAndActiveTrueOrderByLastActivityAtDesc(userId).stream()
                .map(s -> new AuthDtos.SessionDto(
                        s.getId(), s.getDeviceInfo(), s.getIpAddress(), s.isRememberMe(),
                        s.getCreatedAt(), s.getLastActivityAt(), s.getExpiresAt(),
                        s.getId().equals(currentSessionId)
                ))
                .toList();
    }

    @Transactional
    public void revokeUserSession(Long userId, UUID targetSessionId) {
        UserSession session = sessionRepository.findById(targetSessionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Session not found"));
        if (!session.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Cannot revoke another user's session");
        }
        sessionSecurityService.revokeSession(session, "USER_REVOKED_SESSION");
    }

    @Transactional
    public void verifyEmail(String token) {
        User user = userRepository.findByVerificationToken(token)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", "Invalid verification token"));
        if (user.getVerificationTokenExpiresAt() != null && Instant.now().isAfter(user.getVerificationTokenExpiresAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "TOKEN_EXPIRED", "Verification token has expired");
        }
        user.setEmailVerified(true);
        user.setVerificationToken(null);
        user.setVerificationTokenExpiresAt(null);
        userRepository.save(user);
    }

    @Transactional
    public String initiateForgotPassword(String email) {
        User user = userRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT)).orElse(null);
        if (user == null) {
            return null;
        }
        String token = UUID.randomUUID().toString();
        user.setResetPasswordToken(token);
        user.setResetPasswordExpiresAt(Instant.now().plus(Duration.ofHours(1)));
        userRepository.save(user);
        return token;
    }

    @Transactional
    public void resetPassword(AuthDtos.ResetPasswordRequest request) {
        User user = userRepository.findByResetPasswordToken(request.token())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", "Invalid reset token"));
        if (user.getResetPasswordExpiresAt() != null && Instant.now().isAfter(user.getResetPasswordExpiresAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "TOKEN_EXPIRED", "Reset token has expired");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setResetPasswordToken(null);
        user.setResetPasswordExpiresAt(null);
        userRepository.save(user);
        logoutAll(user.getId());
    }

    public AuthDtos.UserSummary toUserSummary(User user) {
        return new AuthDtos.UserSummary(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.isEmailVerified(),
                user.getPreferredLanguage(),
                user.getPreferredTheme(),
                user.getReferralCode(),
                user.getRoles().stream().map(r -> r.getName().name()).toList()
        );
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private String parseDeviceInfo(String ua) {
        if (ua == null || ua.isBlank()) return "Unknown Device";
        if (ua.contains("Mobile")) return "Mobile Browser";
        if (ua.contains("Chrome")) return "Chrome Desktop";
        if (ua.contains("Firefox")) return "Firefox Desktop";
        if (ua.contains("Safari")) return "Safari Desktop";
        return "Web Browser";
    }
}
