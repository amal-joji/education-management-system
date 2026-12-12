package org.visions.ems.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.visions.ems.entity.Role;

import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email address")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record RefreshRequest(
            @NotBlank(message = "Refresh token is required")
            String refreshToken
    ) {}

    public record LogoutRequest(String refreshToken) {}

    public record UserSummary(
            String id,
            String email,
            String fullName,
            String phone,
            Role role,
            boolean active,
            String profileId,
            String preferredLanguage,
            Instant lastLoginAt
    ) {}

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInMs,
            UserSummary user
    ) {}

    public record UpdateSettingsRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 100)
            String fullName,

            @Size(max = 20)
            String phone,

            @Size(max = 10)
            String preferredLanguage
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required")
            String currentPassword,

            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
            String newPassword
    ) {}
}
