package org.visions.ems.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.visions.ems.entity.EnrollmentStatus;

import java.time.Instant;
import java.time.LocalDate;

public final class StudentDtos {
    private StudentDtos() {}

    public record CreateStudentRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 100)
            String fullName,

            LocalDate dateOfBirth,

            @Size(max = 20)
            String gender,

            @NotBlank(message = "Education centre is required")
            String centreId,

            @NotBlank(message = "Class assignment is required")
            String classId,

            @Size(max = 100)
            String guardianName,

            @Size(max = 20)
            String guardianPhone,

            @Size(max = 100)
            String village,

            @Size(max = 120)
            String schoolName,

            LocalDate enrollmentDate,
            EnrollmentStatus enrollmentStatus,

            @Size(max = 500)
            String notes,

            @Email(message = "Invalid login email format")
            String loginEmail,

            @Size(min = 8, max = 100, message = "Login password must be at least 8 characters")
            String loginPassword
    ) {}

    public record UpdateStudentRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 100)
            String fullName,

            LocalDate dateOfBirth,

            @Size(max = 20)
            String gender,

            @NotBlank(message = "Education centre is required")
            String centreId,

            @NotBlank(message = "Class assignment is required")
            String classId,

            @Size(max = 100)
            String guardianName,

            @Size(max = 20)
            String guardianPhone,

            @Size(max = 100)
            String village,

            @Size(max = 120)
            String schoolName,

            EnrollmentStatus enrollmentStatus,

            @Size(max = 500)
            String notes
    ) {}

    public record StudentResponse(
            String id,
            String studentCode,
            String userId,
            String fullName,
            LocalDate dateOfBirth,
            String gender,
            String centreId,
            String centreName,
            String classId,
            String className,
            String guardianName,
            String guardianPhone,
            String village,
            String schoolName,
            LocalDate enrollmentDate,
            EnrollmentStatus enrollmentStatus,
            String notes,
            Instant createdAt
    ) {}
}
