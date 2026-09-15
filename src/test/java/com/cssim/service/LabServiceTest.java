package com.cssim.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cssim.exception.BadRequestException;
import com.cssim.exception.NotFoundException;
import com.cssim.model.AnswerOption;
import com.cssim.model.Difficulty;
import com.cssim.model.Lab;
import com.cssim.model.Scenario;
import com.cssim.model.ScenarioType;
import com.cssim.repository.LabRepository;
import com.cssim.repository.ScenarioRepository;
import com.cssim.web.dto.AnswerOptionRequest;
import com.cssim.web.dto.EvidenceDto;
import com.cssim.web.dto.LabDto;
import com.cssim.web.dto.ScenarioRequest;

@ExtendWith(MockitoExtension.class)
class LabServiceTest {

    private static final String LAB_ID = "lab-1";

    @Mock
    private LabRepository labRepository;

    @Mock
    private ScenarioRepository scenarioRepository;

    private LabService labService;

    private Lab lab;

    @BeforeEach
    void setUp() {
        labService = new LabService(labRepository, scenarioRepository, new ScoringService());
        lab = new Lab("Password Security", "desc", Difficulty.BEGINNER, "Identity and Access", 3);
        lab.setId(LAB_ID);
    }

    private ScenarioRequest request(List<AnswerOptionRequest> options) {
        return new ScenarioRequest(1, ScenarioType.MULTIPLE_CHOICE, "Title", "Text",
                List.of(new EvidenceDto("From", "someone@example.com")), "Explanation", 10, options);
    }

    @Test
    void listsLabsWithTheirScenarioCountAndTotalPoints() {
        Scenario first = new Scenario();
        first.setPoints(10);
        Scenario second = new Scenario();
        second.setPoints(15);

        when(labRepository.findAllByOrderByDisplayOrderAsc()).thenReturn(List.of(lab));
        when(scenarioRepository.findByLabIdOrderByOrderIndexAsc(LAB_ID)).thenReturn(List.of(first, second));

        List<LabDto> labs = labService.listLabs();

        assertThat(labs).hasSize(1);
        assertThat(labs.get(0).scenarioCount()).isEqualTo(2);
        assertThat(labs.get(0).totalPoints()).isEqualTo(25);
    }

    @Test
    void reportsAMissingLab() {
        when(labRepository.findById("nope")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> labService.requireLab("nope")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void createsAScenarioAndDerivesOptionIdsFromTheirText() {
        when(labRepository.findById(LAB_ID)).thenReturn(Optional.of(lab));
        when(scenarioRepository.save(any(Scenario.class))).thenAnswer(call -> call.getArgument(0));

        Scenario scenario = labService.createScenario(LAB_ID, request(List.of(
                new AnswerOptionRequest(null, "A password manager", true),
                new AnswerOptionRequest(null, "A sticky note!", false))));

        assertThat(scenario.getLabId()).isEqualTo(LAB_ID);
        assertThat(scenario.getOptions()).extracting(AnswerOption::getId)
                .containsExactly("a-password-manager", "a-sticky-note");
        assertThat(scenario.correctOption().getText()).isEqualTo("A password manager");
        assertThat(scenario.getEvidence()).hasSize(1);
    }

    @Test
    void keepsAnExplicitlySuppliedOptionId() {
        when(labRepository.findById(LAB_ID)).thenReturn(Optional.of(lab));
        when(scenarioRepository.save(any(Scenario.class))).thenAnswer(call -> call.getArgument(0));

        Scenario scenario = labService.createScenario(LAB_ID, request(List.of(
                new AnswerOptionRequest("phishing", "Phishing", true),
                new AnswerOptionRequest("legit", "Legitimate", false))));

        assertThat(scenario.getOptions()).extracting(AnswerOption::getId).containsExactly("phishing", "legit");
    }

    @Test
    void rejectsAScenarioWithNoCorrectOption() {
        when(labRepository.findById(LAB_ID)).thenReturn(Optional.of(lab));

        assertThatThrownBy(() -> labService.createScenario(LAB_ID, request(List.of(
                new AnswerOptionRequest("a", "A", false),
                new AnswerOptionRequest("b", "B", false)))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("exactly one correct option");

        verify(scenarioRepository, never()).save(any());
    }

    @Test
    void rejectsAScenarioWithMoreThanOneCorrectOption() {
        when(labRepository.findById(LAB_ID)).thenReturn(Optional.of(lab));

        assertThatThrownBy(() -> labService.createScenario(LAB_ID, request(List.of(
                new AnswerOptionRequest("a", "A", true),
                new AnswerOptionRequest("b", "B", true)))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("exactly one correct option");
    }

    @Test
    void refusesToEditAScenarioThroughTheWrongLab() {
        Scenario scenario = new Scenario();
        scenario.setId("sc-1");
        scenario.setLabId("another-lab");
        when(scenarioRepository.findById("sc-1")).thenReturn(Optional.of(scenario));

        assertThatThrownBy(() -> labService.updateScenario(LAB_ID, "sc-1", request(List.of(
                new AnswerOptionRequest("a", "A", true)))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong to lab");
    }

    @Test
    void deletingALabAlsoRemovesItsScenarios() {
        when(labRepository.findById(LAB_ID)).thenReturn(Optional.of(lab));

        labService.deleteLab(LAB_ID);

        verify(scenarioRepository).deleteByLabId(LAB_ID);
        verify(labRepository).delete(lab);
    }
}
