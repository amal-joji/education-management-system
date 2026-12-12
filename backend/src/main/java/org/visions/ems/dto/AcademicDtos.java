package org.visions.ems.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.visions.ems.entity.ProficiencyLevel;

import java.time.Instant;
import java.time.LocalDate;

public final class AcademicDtos {
    private AcademicDtos() {}

    public record AssessmentRequest(
            @NotBlank(message = "Assessment title is required")
            @Size(max = 120)
            String title,

            @NotBlank(message = "Subject is required")
            @Size(max = 60)
            String subject,

            @NotBlank(message = "Centre ID is required")
            String centreId,

            @NotBlank(message = "Class ID is required")
            String classId,

            @NotNull(message = "Assessment date is required")
            LocalDate assessmentDate,

            @DecimalMin(value = "1.0", message = "Max score must be at least 1")
            double maxScore,

            @Size(max = 40)
            String term,

            @Size(max = 300)
            String description
    ) {}

    public record AssessmentResponse(
            String id,
            String title,
            String subject,
            String centreId,
            String centreName,
            String classId,
            String className,
            LocalDate assessmentDate,
            double maxScore,
            String term,
            String description,
            Instant createdAt
    ) {}

    public record ProgressRequest(
            @NotBlank(message = "Student ID is required")
            String studentId,

            String assessmentId,

            @NotBlank(message = "Subject is required")
            @Size(max = 60)
            String subject,

            @NotBlank(message = "Assessment title is required")
            @Size(max = 120)
            String assessmentTitle,

            @DecimalMin(value = "0.0", message = "Score cannot be negative")
            double score,

            @DecimalMin(value = "1.0", message = "Max score must be at least 1")
            double maxScore,

            ProficiencyLevel proficiencyLevel,

            @Size(max = 500)
            String observation,

            LocalDate recordedDate
    ) {}

    public record ProgressResponse(
            String id,
            String studentId,
            String studentCode,
            String studentName,
            String centreId,
            String centreName,
            String classId,
            String className,
            String assessmentId,
            String subject,
            String assessmentTitle,
            double score,
            double maxScore,
            double percentage,
            ProficiencyLevel proficiencyLevel,
            String observation,
            LocalDate recordedDate,
            Instant createdAt
    ) {}
}
