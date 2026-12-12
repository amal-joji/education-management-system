package org.visions.ems.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.visions.ems.dto.CentreDtos.*;
import org.visions.ems.service.CentreService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/classes")
@Tag(name = "Classes", description = "Learning batches and grade groups")
public class ClassController {

    private final CentreService centreService;

    public ClassController(CentreService centreService) {
        this.centreService = centreService;
    }

    @GetMapping
    public ResponseEntity<List<ClassResponse>> listClasses(@RequestParam(required = false) String centreId) {
        return ResponseEntity.ok(centreService.listClasses(centreId));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClassResponse> createClass(@Valid @RequestBody ClassRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(centreService.createClass(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClassResponse> updateClass(
            @PathVariable String id,
            @Valid @RequestBody ClassRequest request
    ) {
        return ResponseEntity.ok(centreService.updateClass(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteClass(@PathVariable String id) {
        centreService.deleteClass(id);
        return ResponseEntity.noContent().build();
    }
}
