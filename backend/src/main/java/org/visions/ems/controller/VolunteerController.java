package org.visions.ems.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.dto.VolunteerDtos.*;
import org.visions.ems.service.VolunteerService;

@RestController
@RequestMapping("/api/v1/volunteers")
@Tag(name = "Volunteers", description = "Volunteer registration and centre assignment")
public class VolunteerController {

    private final VolunteerService volunteerService;

    public VolunteerController(VolunteerService volunteerService) {
        this.volunteerService = volunteerService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PagedResponse<VolunteerResponse>> listVolunteers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(volunteerService.listVolunteers(q, page, size));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('VOLUNTEER')")
    public ResponseEntity<VolunteerResponse> getMyProfile() {
        return ResponseEntity.ok(volunteerService.getMyProfile());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VOLUNTEER')")
    public ResponseEntity<VolunteerResponse> getVolunteer(@PathVariable String id) {
        return ResponseEntity.ok(volunteerService.getVolunteer(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VolunteerResponse> createVolunteer(@Valid @RequestBody CreateVolunteerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(volunteerService.createVolunteer(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<VolunteerResponse> updateVolunteer(
            @PathVariable String id,
            @Valid @RequestBody UpdateVolunteerRequest request
    ) {
        return ResponseEntity.ok(volunteerService.updateVolunteer(id, request));
    }
}
