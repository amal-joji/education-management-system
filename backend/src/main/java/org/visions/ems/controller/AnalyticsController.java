package org.visions.ems.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.visions.ems.dto.AnalyticsDtos.*;
import org.visions.ems.service.AnalyticsService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics", description = "Aggregated real-time metrics from MongoDB pipelines")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardPayload> getDashboard(
            @RequestParam(required = false) String centreId,
            @RequestParam(defaultValue = "14") int days
    ) {
        return ResponseEntity.ok(analyticsService.getDashboardPayload(centreId, days));
    }

    @GetMapping("/overview")
    public ResponseEntity<OverviewMetrics> getOverview(@RequestParam(required = false) String centreId) {
        return ResponseEntity.ok(analyticsService.getOverview(centreId));
    }

    @GetMapping("/attendance-trends")
    public ResponseEntity<List<AttendanceTrendPoint>> getAttendanceTrends(
            @RequestParam(required = false) String centreId,
            @RequestParam(defaultValue = "30") int days
    ) {
        return ResponseEntity.ok(analyticsService.getAttendanceTrends(centreId, days));
    }

    @GetMapping("/centre-attendance")
    public ResponseEntity<List<CentreAttendanceStat>> getCentreAttendance(@RequestParam(required = false) String centreId) {
        return ResponseEntity.ok(analyticsService.getCentreAttendance(centreId));
    }

    @GetMapping("/subject-performance")
    public ResponseEntity<List<SubjectPerformanceStat>> getSubjectPerformance(@RequestParam(required = false) String centreId) {
        return ResponseEntity.ok(analyticsService.getSubjectPerformance(centreId));
    }

    @GetMapping("/enrollment-trends")
    public ResponseEntity<List<EnrollmentTrendPoint>> getEnrollmentTrends(@RequestParam(required = false) String centreId) {
        return ResponseEntity.ok(analyticsService.getEnrollmentTrends(centreId));
    }
}
