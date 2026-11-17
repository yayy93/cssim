package com.cssim.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cssim.model.Attempt;
import com.cssim.service.AppUserPrincipal;
import com.cssim.service.AttemptService;
import com.cssim.web.dto.AttemptDto;
import com.cssim.web.dto.AttemptResultDto;
import com.cssim.web.dto.FeedbackDto;
import com.cssim.web.dto.ScenarioDto;
import com.cssim.web.dto.StartAttemptRequest;
import com.cssim.web.dto.SubmitResponseRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/attempts")
public class AttemptController {

    private final AttemptService attemptService;

    public AttemptController(AttemptService attemptService) {
        this.attemptService = attemptService;
    }

    /** FR-4: start (or resume) a lab attempt. */
    @PostMapping
    public ResponseEntity<AttemptDto> start(@Valid @RequestBody StartAttemptRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        Attempt attempt = attemptService.start(principal.getUserId(), request.labId());
        return ResponseEntity.status(HttpStatus.CREATED).body(attemptService.viewForPlay(attempt));
    }

    @GetMapping("/{id}")
    public AttemptDto get(@PathVariable String id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return AttemptDto.from(
                attemptService.requireOwnedAttempt(id, principal.getUserId(), principal.getRole()));
    }

    /**
     * The next scenario to show, chosen from how this learner is doing so far.
     *
     * <p>Returns 204 when every scenario has been answered, which is the client's signal to
     * finish the attempt.
     */
    @GetMapping("/{id}/next")
    public ResponseEntity<ScenarioDto> nextScenario(@PathVariable String id,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return attemptService.nextScenario(id, principal.getUserId())
                .map(scenario -> ResponseEntity.ok(ScenarioDto.from(scenario)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /** FR-6 to FR-8: submit an answer and get immediate feedback. */
    @PostMapping("/{id}/responses")
    public FeedbackDto submitResponse(@PathVariable String id, @Valid @RequestBody SubmitResponseRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        return attemptService.submitResponse(id, principal.getUserId(), request.scenarioId(),
                request.selectedOptionId());
    }

    /** FR-9 and FR-10: finish the lab and store the final score. */
    @PostMapping("/{id}/complete")
    public AttemptResultDto complete(@PathVariable String id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return attemptService.complete(id, principal.getUserId());
    }

    /** The scored review of an attempt, for re-reading results from the dashboard. */
    @GetMapping("/{id}/result")
    public AttemptResultDto result(@PathVariable String id, @AuthenticationPrincipal AppUserPrincipal principal) {
        return attemptService.buildResult(
                attemptService.requireOwnedAttempt(id, principal.getUserId(), principal.getRole()));
    }
}
