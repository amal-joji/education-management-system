package org.visions.ems.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.visions.ems.entity.AttendanceStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AttendanceDtos {
    private AttendanceDtos() {}

    public record AttendanceRequest(
            @NotBlank(message = "Student ID is required")
            String studentId,

            @NotNull(message = "Date is required")
            LocalDate date,

            @NotNull(message = "Attendance status is required")
            AttendanceStatus status,

            @Size(max = 250)
            String remarks
    ) {}

    public record BulkAttendanceItem(
            @NotBlank(message = "Student ID is required")
            String studentId,

            @NotNull(message = "Status is required")
            AttendanceStatus status,

            @Size(max = 250)
            String remarks
    ) {}

    public record BulkAttendanceRequest(
            @NotBlank(message = "Centre ID is required")
            String centreId,

            @NotBlank(message = "Class ID is required")
            String classId,

            @NotNull(message = "Date is required")
            LocalDate date,

            @NotEmpty(message = "At least one attendance record is required")
            @Valid
            List<BulkAttendanceItem> records
    ) {}

    public record AttendanceUpdateRequest(
            @NotNull(message = "Status is required")
            AttendanceStatus status,

            @Size(max = 250)
            String remarks
    ) {}

    public record AttendanceResponse(
            String id,
            String studentId,
            String studentCode,
            String studentName,
            String centreId,
            String centreName,
            String classId,
            String className,
            LocalDate date,
            AttendanceStatus status,
            String remarks,
            String markedByUserId,
            Instant updatedAt
    ) {}

    public record MonthlyAttendanceSummary(
            int year,
            int month,
            long totalRecords,
            long presentCount,
            long lateCount,
            long absentCount,
            double attendancePercentage
    ) {}
}
