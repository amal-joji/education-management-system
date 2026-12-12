package org.visions.ems.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.visions.ems.entity.Role;

import java.time.Instant;

public final class UserDtos {
    private UserDtos() {}

    public record CreateUserRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
            String password,

            @NotBlank(message = "Full name is required")
            @Size(max = 100)
            String fullName,

            @Size(max = 20)
            String phone,

            @NotNull(message = "Role is required")
            Role role
    ) {}

    public record UpdateUserStatusRequest(boolean active) {}

    public record UserResponse(
            String id,
            String email,
            String fullName,
            String phone,
            Role role,
            boolean active,
            String profileId,
            Instant lastLoginAt,
            Instant createdAt
    ) {}
}
