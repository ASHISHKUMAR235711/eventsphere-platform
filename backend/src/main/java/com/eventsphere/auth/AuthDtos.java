package com.eventsphere.auth;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 150)
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Phone number is required")
            @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Invalid phone number")
            String phoneNumber,

            @NotBlank(message = "Password is required")
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,64}$",
                    message = "Password must be 8+ chars with uppercase, lowercase, digit, and special character"
            )
            String password,

            @NotBlank(message = "Confirm password is required")
            String confirmPassword,

            @AssertTrue(message = "You must accept the terms and conditions")
            boolean termsAccepted
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            boolean rememberMe
    ) {}

    public record ForgotPasswordRequest(@NotBlank @Email String email) {}

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank
            @Pattern(
                    regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,64}$",
                    message = "Password must meet complexity requirements"
            )
            String newPassword
    ) {}

    public record VerifyEmailRequest(@NotBlank String token) {}

    public record UserSummary(
            Long id,
            String fullName,
            String email,
            String phoneNumber,
            boolean emailVerified,
            String preferredLanguage,
            String preferredTheme,
            String referralCode,
            List<String> roles
    ) {}

    public record AuthResponse(
            String accessToken,
            long expiresInMs,
            UUID sessionId,
            UserSummary user
    ) {}

    public record SessionDto(
            UUID id,
            String deviceInfo,
            String ipAddress,
            boolean rememberMe,
            Instant createdAt,
            Instant lastActivityAt,
            Instant expiresAt,
            boolean current
    ) {}
}
