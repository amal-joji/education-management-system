package org.visions.ems.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.visions.ems.dto.CentreDtos.*;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.service.CentreService;

@RestController
@RequestMapping("/api/v1/centres")
@Tag(name = "Education Centres", description = "After-school learning centre management")
public class CentreController {

    private final CentreService centreService;

    public CentreController(CentreService centreService) {
        this.centreService = centreService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<CentreResponse>> listCentres(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return ResponseEntity.ok(centreService.listCentres(page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CentreResponse> getCentre(@PathVariable String id) {
        return ResponseEntity.ok(centreService.getCentre(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CentreResponse> createCentre(@Valid @RequestBody CentreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(centreService.createCentre(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CentreResponse> updateCentre(
            @PathVariable String id,
            @Valid @RequestBody CentreRequest request
    ) {
        return ResponseEntity.ok(centreService.updateCentre(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCentre(@PathVariable String id) {
        centreService.deleteCentre(id);
        return ResponseEntity.noContent().build();
    }
}
