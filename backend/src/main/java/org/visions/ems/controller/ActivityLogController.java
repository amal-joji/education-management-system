package org.visions.ems.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.visions.ems.dto.ActivityDtos.ActivityLogResponse;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.service.ActivityLogService;

@RestController
@RequestMapping("/api/v1/activity-logs")
@PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
@Tag(name = "Activity Logs", description = "Audit trail for administrative and academic actions")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    public ActivityLogController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ActivityLogResponse>> getRecentLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        return ResponseEntity.ok(activityLogService.getRecentLogs(page, size));
    }
}
