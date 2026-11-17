package com.cssim.web;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.boot.test.context.SpringBootTest;

import com.cssim.model.AnswerOption;
import com.cssim.model.Difficulty;
import com.cssim.model.Scenario;
import com.cssim.model.ScenarioType;
import com.cssim.service.LabService;
import com.cssim.service.ScoringService;
import com.cssim.service.ScoringService.Grade;

@SpringBootTest
class ScenarioControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private ScenarioController scenarioController;

    @MockitoBean
    private LabService labService;

    @MockitoBean
    private ScoringService scoringService;

    private Scenario testScenario;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(scenarioController).build();

        testScenario = new Scenario();
        testScenario.setId("test-scenario-id");
        testScenario.setLabId("test-lab-id");
        testScenario.setScenarioText("A test scenario");
        testScenario.setType(ScenarioType.MULTIPLE_CHOICE);
        testScenario.setExplanation("Because it's a test");

        AnswerOption opt1 = new AnswerOption("opt1", "Option 1", true);
        AnswerOption opt2 = new AnswerOption("opt2", "Option 2", false);
        testScenario.setOptions(List.of(opt1, opt2));
    }

    @Test
    void pool_returnsScenariosWithAnswerKeyStripped() throws Exception {
        // Arrange
        when(labService.scenariosByDifficulty(Difficulty.BEGINNER)).thenReturn(List.of(testScenario));

        // Act & Assert
        mockMvc.perform(get("/api/scenarios")
                .param("difficulty", "BEGINNER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("test-scenario-id"))
                .andExpect(jsonPath("$[0].scenarioText").value("A test scenario"))
                .andExpect(jsonPath("$[0].explanation").doesNotExist()) // Answer key is stripped
                .andExpect(jsonPath("$[0].options[0].correct").doesNotExist()); // Answer key is stripped
    }

    @Test
    void check_gradesAnswerWithoutRecording() throws Exception {
        // Arrange
        String scenarioId = "test-scenario-id";
        String selectedOptionId = "opt1";

        when(labService.requireScenario(scenarioId)).thenReturn(testScenario);

        Grade grade = new Grade(true, 10, "opt1", "Correct!");
        when(scoringService.grade(eq(testScenario), eq(selectedOptionId))).thenReturn(grade);

        // Act & Assert
        mockMvc.perform(post("/api/scenarios/{id}/answer", scenarioId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"selectedOptionId\":\"" + selectedOptionId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.correctOptionId").value("opt1"))
                .andExpect(jsonPath("$.explanation").value("Correct!"))
                .andExpect(jsonPath("$.points").value(10));
    }
}
