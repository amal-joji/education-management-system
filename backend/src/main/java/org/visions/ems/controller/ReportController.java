package org.visions.ems.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.visions.ems.entity.EnrollmentStatus;
import org.visions.ems.service.ReportService;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
@Tag(name = "Reports", description = "Downloadable CSV reports for offline reporting")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/export/attendance")
    public ResponseEntity<byte[]> exportAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String centreId,
            @RequestParam(required = false) String classId,
            @RequestParam(required = false) String studentId
    ) {
        byte[] csv = reportService.exportAttendanceCsv(dateFrom, dateTo, centreId, classId, studentId);
        return csvResponse("attendance-report-" + LocalDate.now() + ".csv", csv);
    }

    @GetMapping("/export/students")
    public ResponseEntity<byte[]> exportStudents(
            @RequestParam(required = false) String centreId,
            @RequestParam(required = false) String classId,
            @RequestParam(required = false) EnrollmentStatus status
    ) {
        byte[] csv = reportService.exportStudentsCsv(centreId, classId, status);
        return csvResponse("students-directory-" + LocalDate.now() + ".csv", csv);
    }

    @GetMapping("/export/progress")
    public ResponseEntity<byte[]> exportProgress(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String centreId,
            @RequestParam(required = false) String classId,
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String subject
    ) {
        byte[] csv = reportService.exportProgressCsv(dateFrom, dateTo, centreId, classId, studentId, subject);
        return csvResponse("academic-progress-" + LocalDate.now() + ".csv", csv);
    }

    private ResponseEntity<byte[]> csvResponse(String filename, byte[] bytes) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .contentLength(bytes.length)
                .body(bytes);
    }
}
