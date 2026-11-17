package com.cssim.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.cssim.exception.BadRequestException;
import com.cssim.exception.NotFoundException;
import com.cssim.model.AnswerOption;
import com.cssim.model.Difficulty;
import com.cssim.model.EvidenceItem;
import com.cssim.model.Lab;
import com.cssim.model.Scenario;
import com.cssim.repository.LabRepository;
import com.cssim.repository.ScenarioRepository;
import com.cssim.web.dto.AnswerOptionRequest;
import com.cssim.web.dto.LabDto;
import com.cssim.web.dto.LabRequest;
import com.cssim.web.dto.ScenarioRequest;

@Service
public class LabService {

    private final LabRepository labRepository;

    private final ScenarioRepository scenarioRepository;

    private final ScoringService scoringService;

    public LabService(LabRepository labRepository, ScenarioRepository scenarioRepository,
            ScoringService scoringService) {
        this.labRepository = labRepository;
        this.scenarioRepository = scenarioRepository;
        this.scoringService = scoringService;
    }

    /** FR-3. */
    public List<LabDto> listLabs() {
        return labRepository.findAllByOrderByDisplayOrderAsc().stream()
                .map(this::toDto)
                .toList();
    }

    public LabDto getLab(String labId) {
        return toDto(requireLab(labId));
    }

    public Lab requireLab(String labId) {
        return labRepository.findById(labId)
                .orElseThrow(() -> new NotFoundException("Lab not found: " + labId));
    }

    /** FR-5. Ordered scenarios for a lab, including the answer key — callers must strip it. */
    public List<Scenario> scenariosFor(String labId) {
        return scenarioRepository.findByLabIdOrderByOrderIndexAsc(labId);
    }

    /**
     * Scenarios drawn from every lab of a given difficulty, ordered by lab then position.
     * A null difficulty returns the whole catalogue.
     */
    public List<Scenario> scenariosByDifficulty(Difficulty difficulty) {
        return labRepository.findAllByOrderByDisplayOrderAsc().stream()
                .filter(lab -> difficulty == null || lab.getDifficulty() == difficulty)
                .flatMap(lab -> scenariosFor(lab.getId()).stream())
                .toList();
    }

    public Scenario requireScenario(String scenarioId) {
        return scenarioRepository.findById(scenarioId)
                .orElseThrow(() -> new NotFoundException("Scenario not found: " + scenarioId));
    }

    private LabDto toDto(Lab lab) {
        List<Scenario> scenarios = scenariosFor(lab.getId());
        return LabDto.from(lab, scenarios.size(), scoringService.maxScore(scenarios));
    }

    // ---------------------------------------------------------------- admin (FR-12)

    public Lab createLab(LabRequest request) {
        Lab lab = new Lab(request.title(), request.description(), request.difficulty(),
                request.category(), request.displayOrder());
        return labRepository.save(lab);
    }

    public Lab updateLab(String labId, LabRequest request) {
        Lab lab = requireLab(labId);
        lab.setTitle(request.title());
        lab.setDescription(request.description());
        lab.setDifficulty(request.difficulty());
        lab.setCategory(request.category());
        lab.setDisplayOrder(request.displayOrder());
        return labRepository.save(lab);
    }

    /** Removes a lab together with its scenarios so no orphans are left behind. */
    public void deleteLab(String labId) {
        Lab lab = requireLab(labId);
        scenarioRepository.deleteByLabId(lab.getId());
        labRepository.delete(lab);
    }

    public Scenario createScenario(String labId, ScenarioRequest request) {
        Lab lab = requireLab(labId);
        Scenario scenario = new Scenario();
        scenario.setLabId(lab.getId());
        applyScenarioRequest(scenario, request);
        return scenarioRepository.save(scenario);
    }

    public Scenario updateScenario(String labId, String scenarioId, ScenarioRequest request) {
        Scenario scenario = requireScenario(scenarioId);
        if (!scenario.getLabId().equals(labId)) {
            throw new BadRequestException("Scenario " + scenarioId + " does not belong to lab " + labId);
        }
        applyScenarioRequest(scenario, request);
        return scenarioRepository.save(scenario);
    }

    public void deleteScenario(String labId, String scenarioId) {
        Scenario scenario = requireScenario(scenarioId);
        if (!scenario.getLabId().equals(labId)) {
            throw new BadRequestException("Scenario " + scenarioId + " does not belong to lab " + labId);
        }
        scenarioRepository.delete(scenario);
    }

    private void applyScenarioRequest(Scenario scenario, ScenarioRequest request) {
        long correctCount = request.options().stream().filter(AnswerOptionRequest::correct).count();
        if (correctCount != 1) {
            throw new BadRequestException("A scenario must have exactly one correct option (found "
                    + correctCount + ").");
        }

        scenario.setOrderIndex(request.orderIndex());
        scenario.setType(request.type());
        scenario.setTitle(request.title());
        scenario.setScenarioText(request.scenarioText());
        scenario.setExplanation(request.explanation());
        scenario.setPoints(request.points());
        scenario.setEvidence(request.evidence() == null ? List.of()
                : request.evidence().stream().map(this::toEvidenceItem).toList());

        List<AnswerOption> options = request.options().stream()
                .map(o -> new AnswerOption(
                        o.id() == null || o.id().isBlank() ? slug(o.text()) : o.id(),
                        o.text(),
                        o.correct()))
                .toList();
        scenario.setOptions(options);
    }

    private EvidenceItem toEvidenceItem(com.cssim.web.dto.EvidenceDto evidence) {
        EvidenceItem item = new EvidenceItem(evidence.label(), evidence.value());
        String kind = evidence.mediaKind() == null ? "" : evidence.mediaKind().trim().toLowerCase();
        String src = evidence.mediaSrc() == null ? "" : evidence.mediaSrc().trim();
        if (kind.isEmpty() && src.isEmpty()) {
            return item;
        }
        if (!kind.equals("image") && !kind.equals("video") && !kind.equals("audio")) {
            throw new BadRequestException("Media kind must be image, video, or audio.");
        }
        if (!src.startsWith("/media/") || src.contains("..") || src.contains("\\") || src.contains("://")) {
            throw new BadRequestException("Media must be a file under /media/.");
        }
        item.setMediaKind(kind);
        item.setMediaSrc(src);
        return item;
    }

    /** Builds a stable, readable option id from its text when the admin did not supply one. */
    private String slug(String text) {
        String base = text.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (base.length() > 40) {
            base = base.substring(0, 40);
        }
        return base.isEmpty() ? "option" : base;
    }
}
