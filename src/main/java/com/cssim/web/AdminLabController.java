package com.cssim.web;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cssim.model.Lab;
import com.cssim.model.Scenario;
import com.cssim.service.LabService;
import com.cssim.web.dto.LabRequest;
import com.cssim.web.dto.ScenarioRequest;

import jakarta.validation.Valid;

/**
 * FR-12: lab management. Locked to ROLE_ADMIN by SecurityConfig. Unlike the student
 * endpoints these return the full documents, answer key included.
 */
@RestController
@RequestMapping("/api/admin/labs")
public class AdminLabController {

    private final LabService labService;

    public AdminLabController(LabService labService) {
        this.labService = labService;
    }

    @PostMapping
    public ResponseEntity<Lab> createLab(@Valid @RequestBody LabRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(labService.createLab(request));
    }

    @PutMapping("/{labId}")
    public Lab updateLab(@PathVariable String labId, @Valid @RequestBody LabRequest request) {
        return labService.updateLab(labId, request);
    }

    @DeleteMapping("/{labId}")
    public ResponseEntity<Void> deleteLab(@PathVariable String labId) {
        labService.deleteLab(labId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{labId}/scenarios")
    public List<Scenario> listScenarios(@PathVariable String labId) {
        labService.requireLab(labId);
        return labService.scenariosFor(labId);
    }

    @PostMapping("/{labId}/scenarios")
    public ResponseEntity<Scenario> createScenario(@PathVariable String labId,
            @Valid @RequestBody ScenarioRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(labService.createScenario(labId, request));
    }

    @PutMapping("/{labId}/scenarios/{scenarioId}")
    public Scenario updateScenario(@PathVariable String labId, @PathVariable String scenarioId,
            @Valid @RequestBody ScenarioRequest request) {
        return labService.updateScenario(labId, scenarioId, request);
    }

    @DeleteMapping("/{labId}/scenarios/{scenarioId}")
    public ResponseEntity<Void> deleteScenario(@PathVariable String labId, @PathVariable String scenarioId) {
        labService.deleteScenario(labId, scenarioId);
        return ResponseEntity.noContent().build();
    }
}
