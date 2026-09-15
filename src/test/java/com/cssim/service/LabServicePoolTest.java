package com.cssim.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cssim.model.Difficulty;
import com.cssim.model.Lab;
import com.cssim.model.Scenario;
import com.cssim.repository.LabRepository;
import com.cssim.repository.ScenarioRepository;

/** The question pools the escape-room game draws each level from. */
@ExtendWith(MockitoExtension.class)
class LabServicePoolTest {

    @Mock
    private LabRepository labRepository;

    @Mock
    private ScenarioRepository scenarioRepository;

    private LabService labService;

    private Lab beginner;
    private Lab intermediate;
    private Lab advanced;

    @BeforeEach
    void setUp() {
        labService = new LabService(labRepository, scenarioRepository, new ScoringService());

        beginner = lab("lab-b", "Phishing", Difficulty.BEGINNER);
        intermediate = lab("lab-i", "MFA", Difficulty.INTERMEDIATE);
        advanced = lab("lab-a", "Logs", Difficulty.ADVANCED);
    }

    private Lab lab(String id, String title, Difficulty difficulty) {
        Lab lab = new Lab(title, "desc", difficulty, "cat", 1);
        lab.setId(id);
        return lab;
    }

    private Scenario scenario(String id, String labId) {
        Scenario scenario = new Scenario();
        scenario.setId(id);
        scenario.setLabId(labId);
        return scenario;
    }

    @Test
    void poolContainsOnlyScenariosFromLabsOfThatDifficulty() {
        when(labRepository.findAllByOrderByDisplayOrderAsc())
                .thenReturn(List.of(beginner, intermediate, advanced));
        when(scenarioRepository.findByLabIdOrderByOrderIndexAsc("lab-i"))
                .thenReturn(List.of(scenario("s1", "lab-i"), scenario("s2", "lab-i")));

        List<Scenario> pool = labService.scenariosByDifficulty(Difficulty.INTERMEDIATE);

        assertThat(pool).extracting(Scenario::getId).containsExactly("s1", "s2");
    }

    @Test
    void aNullDifficultyReturnsTheWholeCatalogue() {
        when(labRepository.findAllByOrderByDisplayOrderAsc())
                .thenReturn(List.of(beginner, advanced));
        when(scenarioRepository.findByLabIdOrderByOrderIndexAsc("lab-b"))
                .thenReturn(List.of(scenario("b1", "lab-b")));
        when(scenarioRepository.findByLabIdOrderByOrderIndexAsc("lab-a"))
                .thenReturn(List.of(scenario("a1", "lab-a"), scenario("a2", "lab-a")));

        assertThat(labService.scenariosByDifficulty(null))
                .extracting(Scenario::getId).containsExactly("b1", "a1", "a2");
    }

    @Test
    void anUnusedDifficultyYieldsAnEmptyPool() {
        when(labRepository.findAllByOrderByDisplayOrderAsc()).thenReturn(List.of(beginner));

        assertThat(labService.scenariosByDifficulty(Difficulty.ADVANCED)).isEmpty();
    }
}
