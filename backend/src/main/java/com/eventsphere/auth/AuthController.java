package com.eventsphere.auth;

import com.eventsphere.common.ApiResponse;
import com.eventsphere.security.AuthenticatedUser;
import com.eventsphere.security.SecurityUtils;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final String REFRESH_COOKIE_NAME = "es_refresh_token";
    private final AuthService authService;
    private final boolean cookieSecure;
    private final String sameSite;

    public AuthController(
            AuthService authService,
            @Value("${eventsphere.security.cookie.secure:false}") boolean cookieSecure,
            @Value("${eventsphere.security.cookie.same-site:Lax}") String sameSite
    ) {
        this.authService = authService;
        this.cookieSecure = cookieSecure;
        this.sameSite = sameSite;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthDtos.UserSummary>> register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Registration successful", authService.register(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthDtos.AuthResponse>> login(
            @Valid @RequestBody AuthDtos.LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        String ip = httpRequest.getRemoteAddr();
        String ua = httpRequest.getHeader("User-Agent");
        AuthService.LoginOutcome outcome = authService.login(request, ip, ua);
        setRefreshCookie(httpResponse, outcome.rawRefreshToken(), outcome.refreshMaxAgeSeconds());
        return ResponseEntity.ok(ApiResponse.ok("Login successful", outcome.response()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthDtos.AuthResponse>> refresh(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String rawRefresh = extractRefreshCookie(request);
        AuthService.LoginOutcome outcome = authService.refresh(rawRefresh);
        setRefreshCookie(response, outcome.rawRefreshToken(), outcome.refreshMaxAgeSeconds());
        return ResponseEntity.ok(ApiResponse.ok("Token refreshed", outcome.response()));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletResponse response) {
        AuthenticatedUser user = SecurityUtils.currentUser();
        authService.logout(user.sessionId());
        clearRefreshCookie(response);
        return ResponseEntity.ok(ApiResponse.ok("Logged out", null));
    }

    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<Void>> logoutAll(HttpServletResponse response) {
        AuthenticatedUser user = SecurityUtils.currentUser();
        authService.logoutAll(user.userId());
        clearRefreshCookie(response);
        return ResponseEntity.ok(ApiResponse.ok("Logged out from all devices", null));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody AuthDtos.ForgotPasswordRequest request) {
        authService.initiateForgotPassword(request.email());
        return ResponseEntity.ok(ApiResponse.ok("If the email exists, a reset link has been sent", null));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody AuthDtos.ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.ok("Password reset successful", null));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(@Valid @RequestBody AuthDtos.VerifyEmailRequest request) {
        authService.verifyEmail(request.token());
        return ResponseEntity.ok(ApiResponse.ok("Email verified successfully", null));
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<List<AuthDtos.SessionDto>>> sessions() {
        AuthenticatedUser user = SecurityUtils.currentUser();
        return ResponseEntity.ok(ApiResponse.ok(authService.getActiveSessions(user.userId(), user.sessionId())));
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<ApiResponse<Void>> revokeSession(@PathVariable UUID id) {
        AuthenticatedUser user = SecurityUtils.currentUser();
        authService.revokeUserSession(user.userId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Session revoked", null));
    }

    private void setRefreshCookie(HttpServletResponse response, String token, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(sameSite)
                .path("/api/auth")
                .maxAge(maxAgeSeconds)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(sameSite)
                .path("/api/auth")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> REFRESH_COOKIE_NAME.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
