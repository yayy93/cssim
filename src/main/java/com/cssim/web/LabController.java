package com.cssim.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cssim.service.LabService;
import com.cssim.web.dto.LabDto;
import com.cssim.web.dto.ScenarioDto;

@RestController
@RequestMapping("/api/labs")
public class LabController {

    private final LabService labService;

    public LabController(LabService labService) {
        this.labService = labService;
    }

    /** FR-3. */
    @GetMapping
    public List<LabDto> listLabs() {
        return labService.listLabs();
    }

    @GetMapping("/{id}")
    public LabDto getLab(@PathVariable String id) {
        return labService.getLab(id);
    }

    /** FR-5. ScenarioDto omits the answer key, so students cannot read it from the response. */
    @GetMapping("/{id}/scenarios")
    public List<ScenarioDto> getScenarios(@PathVariable String id) {
        labService.requireLab(id);
        return labService.scenariosFor(id).stream().map(ScenarioDto::from).toList();
    }
}
