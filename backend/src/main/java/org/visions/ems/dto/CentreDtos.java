package org.visions.ems.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class CentreDtos {
    private CentreDtos() {}

    public record CentreRequest(
            @NotBlank(message = "Centre code is required")
            @Size(max = 20)
            String code,

            @NotBlank(message = "Centre name is required")
            @Size(max = 120)
            String name,

            @NotBlank(message = "District is required")
            @Size(max = 80)
            String district,

            @NotBlank(message = "Village or town is required")
            @Size(max = 100)
            String villageOrTown,

            @Size(max = 60)
            String state,

            @Size(max = 240)
            String address,

            @Size(max = 100)
            String coordinatorName,

            @Size(max = 20)
            String contactPhone,

            @Min(value = 1, message = "Capacity must be at least 1")
            int capacity,

            Boolean active
    ) {}

    public record CentreResponse(
            String id,
            String code,
            String name,
            String district,
            String villageOrTown,
            String state,
            String address,
            String coordinatorName,
            String contactPhone,
            int capacity,
            boolean active,
            long studentCount,
            long classCount,
            Instant createdAt
    ) {}

    public record ClassRequest(
            @NotBlank(message = "Class code is required")
            @Size(max = 30)
            String code,

            @NotBlank(message = "Class name is required")
            @Size(max = 120)
            String name,

            @NotBlank(message = "Grade level is required")
            @Size(max = 40)
            String gradeLevel,

            @NotBlank(message = "Education centre is required")
            String centreId,

            @Size(max = 100)
            String schedule,

            @Size(max = 20)
            String academicYear,

            List<String> subjects,
            Boolean active
    ) {}

    public record ClassResponse(
            String id,
            String code,
            String name,
            String gradeLevel,
            String centreId,
            String centreName,
            String schedule,
            String academicYear,
            List<String> subjects,
            boolean active,
            Instant createdAt
    ) {}
}
