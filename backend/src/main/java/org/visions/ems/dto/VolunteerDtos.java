package org.visions.ems.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.visions.ems.entity.VolunteerStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class VolunteerDtos {
    private VolunteerDtos() {}

    public record CreateVolunteerRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 100)
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Initial password is required")
            @Size(min = 8, max = 100)
            String password,

            @Size(max = 20)
            String phone,

            List<String> assignedCentreIds,
            List<String> assignedClassIds,
            List<String> subjects,

            @Size(max = 120)
            String qualification,

            LocalDate joinedDate
    ) {}

    public record UpdateVolunteerRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 100)
            String fullName,

            @Size(max = 20)
            String phone,

            List<String> assignedCentreIds,
            List<String> assignedClassIds,
            List<String> subjects,

            @Size(max = 120)
            String qualification,

            VolunteerStatus status
    ) {}

    public record VolunteerResponse(
            String id,
            String volunteerCode,
            String userId,
            String fullName,
            String email,
            String phone,
            List<String> assignedCentreIds,
            List<String> assignedCentreNames,
            List<String> assignedClassIds,
            List<String> subjects,
            String qualification,
            LocalDate joinedDate,
            VolunteerStatus status,
            Instant createdAt
    ) {}
}
