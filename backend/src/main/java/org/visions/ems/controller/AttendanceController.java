package org.visions.ems.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.visions.ems.dto.AttendanceDtos.*;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.service.AttendanceService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/attendance")
@Tag(name = "Attendance", description = "Daily attendance marking, bulk entry, history, and monthly summaries")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<AttendanceResponse>> listAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String centreId,
            @RequestParam(required = false) String classId,
            @RequestParam(required = false) String studentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        return ResponseEntity.ok(attendanceService.listAttendance(
                date, startDate, endDate, centreId, classId, studentId, page, size));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<AttendanceResponse> markSingle(@Valid @RequestBody AttendanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attendanceService.markSingle(request));
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<List<AttendanceResponse>> markBulk(@Valid @RequestBody BulkAttendanceRequest request) {
        return ResponseEntity.ok(attendanceService.markBulk(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<AttendanceResponse> updateAttendance(
            @PathVariable String id,
            @Valid @RequestBody AttendanceUpdateRequest request
    ) {
        return ResponseEntity.ok(attendanceService.updateAttendance(id, request));
    }

    @GetMapping("/summary/monthly")
    public ResponseEntity<MonthlyAttendanceSummary> getMonthlySummary(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(required = false) String centreId,
            @RequestParam(required = false) String studentId
    ) {
        return ResponseEntity.ok(attendanceService.getMonthlySummary(year, month, centreId, studentId));
    }
}
