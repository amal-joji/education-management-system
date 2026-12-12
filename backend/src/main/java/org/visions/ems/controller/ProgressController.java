package org.visions.ems.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.visions.ems.dto.AcademicDtos.*;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.service.AcademicService;

@RestController
@RequestMapping("/api/v1/progress")
@Tag(name = "Student Progress", description = "Subject scores, proficiency levels, and volunteer observations")
public class ProgressController {

    private final AcademicService academicService;

    public ProgressController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ProgressResponse>> listProgress(
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String centreId,
            @RequestParam(required = false) String classId,
            @RequestParam(required = false) String subject,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(academicService.listProgress(studentId, centreId, classId, subject, page, size));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<ProgressResponse> recordProgress(@Valid @RequestBody ProgressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.recordProgress(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<ProgressResponse> updateProgress(
            @PathVariable String id,
            @Valid @RequestBody ProgressRequest request
    ) {
        return ResponseEntity.ok(academicService.updateProgress(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<Void> deleteProgress(@PathVariable String id) {
        academicService.deleteProgress(id);
        return ResponseEntity.noContent().build();
    }
}
