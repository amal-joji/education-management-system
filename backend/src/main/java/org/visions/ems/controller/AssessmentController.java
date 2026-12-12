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
@RequestMapping("/api/v1/assessments")
@Tag(name = "Assessments", description = "Academic assessment management")
public class AssessmentController {

    private final AcademicService academicService;

    public AssessmentController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<AssessmentResponse>> listAssessments(
            @RequestParam(required = false) String centreId,
            @RequestParam(required = false) String classId,
            @RequestParam(required = false) String subject,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(academicService.listAssessments(centreId, classId, subject, page, size));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<AssessmentResponse> createAssessment(@Valid @RequestBody AssessmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createAssessment(request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<Void> deleteAssessment(@PathVariable String id) {
        academicService.deleteAssessment(id);
        return ResponseEntity.noContent().build();
    }
}
