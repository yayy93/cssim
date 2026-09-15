using System;

namespace Cssim.Sim
{
    /// <summary>
    /// Serializable mirrors of the Spring Boot DTOs. Field names must match the JSON
    /// exactly, because JsonUtility maps by field name.
    /// </summary>
    [Serializable]
    public class UserDto
    {
        public string id;
        public string username;
        public string email;
        public string role;
    }

    [Serializable]
    public class LabDto
    {
        public string id;
        public string title;
        public string description;
        public string difficulty;
        public string category;
        public int displayOrder;
        public int scenarioCount;
        public int totalPoints;
    }

    [Serializable]
    public class EvidenceDto
    {
        public string label;
        public string value;
    }

    [Serializable]
    public class OptionDto
    {
        public string id;
        public string text;
    }

    [Serializable]
    public class ScenarioDto
    {
        public string id;
        public string labId;
        public int orderIndex;
        public string type;
        public string title;
        public string scenarioText;
        public EvidenceDto[] evidence;
        public int points;
        public OptionDto[] options;
    }

    [Serializable]
    public class AttemptDto
    {
        public string id;
        public string labId;
        public string labTitle;
        public string status;
        public int score;
        public int maxScore;
        public int totalScenarios;
        public int answeredCount;
    }

    [Serializable]
    public class FeedbackDto
    {
        public bool correct;
        public int pointsAwarded;
        public string correctOptionId;
        public string explanation;
        public int runningScore;
        public int answeredCount;
        public int totalScenarios;
        public bool allScenariosAnswered;
    }

    [Serializable]
    public class AttemptResultDto
    {
        public string attemptId;
        public string labId;
        public string labTitle;
        public int score;
        public int maxScore;
        public int percentage;
        public string performanceBand;
        public int correctCount;
        public int totalScenarios;
    }

    /// <summary>Verdict from POST /api/scenarios/{id}/answer, which grades repeats.</summary>
    [Serializable]
    public class AnswerCheckDto
    {
        public bool correct;
        public string correctOptionId;
        public string explanation;
        public int points;
    }

    [Serializable]
    public class AnswerCheckBody
    {
        public string selectedOptionId;

        public AnswerCheckBody(string selectedOptionId)
        {
            this.selectedOptionId = selectedOptionId;
        }
    }

    [Serializable]
    public class ApiErrorDto
    {
        public int status;
        public string error;
        public string message;
    }

    // Request bodies.

    [Serializable]
    public class StartAttemptBody
    {
        public string labId;

        public StartAttemptBody(string labId)
        {
            this.labId = labId;
        }
    }

    [Serializable]
    public class SubmitResponseBody
    {
        public string scenarioId;
        public string selectedOptionId;

        public SubmitResponseBody(string scenarioId, string selectedOptionId)
        {
            this.scenarioId = scenarioId;
            this.selectedOptionId = selectedOptionId;
        }
    }
}
