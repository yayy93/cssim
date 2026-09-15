using System.Collections;
using System.Text;
using UnityEngine;
using UnityEngine.UI;

namespace Cssim.Sim
{
    /// <summary>
    /// Runs a lab on the main console: signs in check, loads the lab and its scenarios,
    /// submits each answer, and shows the graded feedback. All grading happens in the Java
    /// backend, so scores land in the same progress dashboard as the web client.
    /// </summary>
    public class SimController : MonoBehaviour
    {
        /// <summary>Used when the page does not name a lab in its query string.</summary>
        private const string DefaultLabTitle = "Security Log Analysis";

        private ApiClient api;
        private ScreenSurface screen;

        // Main-screen widgets.
        private Text headerLeft;
        private Text headerRight;
        private Text titleText;
        private Text promptText;
        private Text evidenceText;
        private RectTransform optionsArea;
        private RectTransform feedbackArea;
        private Text verdictText;
        private Text explanationText;
        private Button advanceButton;
        private Text advanceLabel;
        private Text statusText;

        private float surfaceWidth;
        private float surfaceHeight;

        private LabDto lab;
        private AttemptDto attempt;
        private ScenarioDto[] scenarios;
        private int index;
        private bool busy;

        public void Begin(ApiClient client, ScreenSurface mainScreen)
        {
            api = client;
            screen = mainScreen;
            surfaceWidth = screen.Surface.sizeDelta.x;
            surfaceHeight = screen.Surface.sizeDelta.y;

            BuildConsole();
            StartCoroutine(Run());
        }

        // ------------------------------------------------------------------ console layout

        private void BuildConsole()
        {
            RectTransform content = screen.Content(0f);

            Image header = UiKit.Block("Header", content, new Color(0.055f, 0.07f, 0.12f));
            UiKit.Place(header.rectTransform, 0f, 0f, surfaceWidth, 74f);
            header.raycastTarget = false;

            Image headerAccent = UiKit.Block("HeaderAccent", content, UiKit.Violet);
            UiKit.Place(headerAccent.rectTransform, 0f, 74f, surfaceWidth, 3f);
            headerAccent.raycastTarget = false;

            headerLeft = UiKit.Label("HeaderLeft", content, "CSSIM  //  SECURITY OPERATIONS", 24,
                UiKit.Violet, TextAnchor.MiddleLeft, FontStyle.Bold);
            UiKit.Place(headerLeft.rectTransform, 34f, 0f, surfaceWidth * 0.6f, 74f);
            headerLeft.raycastTarget = false;

            headerRight = UiKit.Label("HeaderRight", content, "", 24, UiKit.TextDim, TextAnchor.MiddleRight);
            UiKit.Place(headerRight.rectTransform, surfaceWidth * 0.38f - 34f, 0f, surfaceWidth * 0.62f, 74f);
            headerRight.raycastTarget = false;

            titleText = UiKit.Label("Title", content, "Connecting...", 44, UiKit.TextBright,
                TextAnchor.UpperLeft, FontStyle.Bold);
            UiKit.Place(titleText.rectTransform, 34f, 104f, surfaceWidth - 68f, 58f);
            titleText.raycastTarget = false;

            promptText = UiKit.Label("Prompt", content, "", 24, UiKit.TextDim);
            UiKit.Place(promptText.rectTransform, 34f, 166f, surfaceWidth - 68f, 74f);
            promptText.raycastTarget = false;

            Image evidencePanel = UiKit.Block("EvidencePanel", content, new Color(0.036f, 0.046f, 0.08f));
            UiKit.Place(evidencePanel.rectTransform, 34f, 248f, surfaceWidth - 68f, 344f);
            evidencePanel.raycastTarget = false;

            Image evidenceEdge = UiKit.Block("EvidenceEdge", evidencePanel.transform, UiKit.Cyan);
            evidenceEdge.rectTransform.anchorMin = new Vector2(0f, 0f);
            evidenceEdge.rectTransform.anchorMax = new Vector2(0f, 1f);
            evidenceEdge.rectTransform.pivot = new Vector2(0f, 0.5f);
            evidenceEdge.rectTransform.sizeDelta = new Vector2(4f, 0f);
            evidenceEdge.raycastTarget = false;

            evidenceText = UiKit.Label("Evidence", evidencePanel.transform, "", 21, UiKit.TextBright);
            UiKit.Fill(evidenceText.rectTransform, 26f, 18f, 22f, 14f);
            evidenceText.lineSpacing = 1.25f;
            evidenceText.raycastTarget = false;

            // The interaction area runs from below the evidence panel to just above the
            // status line, so nothing is pushed off the bottom of the screen.
            float areaTop = 604f;
            float areaHeight = surfaceHeight - areaTop - 46f;

            optionsArea = UiKit.Rect("Options", content);
            UiKit.Place(optionsArea, 34f, areaTop, surfaceWidth - 68f, areaHeight);

            feedbackArea = UiKit.Rect("Feedback", content);
            UiKit.Place(feedbackArea, 34f, areaTop, surfaceWidth - 68f, areaHeight);
            feedbackArea.gameObject.SetActive(false);

            verdictText = UiKit.Label("Verdict", feedbackArea, "", 30, UiKit.Ok,
                TextAnchor.UpperLeft, FontStyle.Bold);
            UiKit.Place(verdictText.rectTransform, 0f, 0f, surfaceWidth - 68f, 40f);
            verdictText.raycastTarget = false;

            explanationText = UiKit.Label("Explanation", feedbackArea, "", 22, UiKit.TextBright);
            UiKit.Place(explanationText.rectTransform, 0f, 46f, surfaceWidth - 68f, areaHeight - 116f);
            explanationText.lineSpacing = 1.2f;
            explanationText.raycastTarget = false;

            advanceButton = UiKit.OptionButton(feedbackArea, "Next", 0f, areaHeight - 62f, 340f, 58f, UiKit.Violet);
            advanceLabel = advanceButton.GetComponentInChildren<Text>();

            statusText = UiKit.Label("Status", content, "", 19, UiKit.TextDim, TextAnchor.LowerLeft);
            UiKit.Place(statusText.rectTransform, 34f, surfaceHeight - 36f, surfaceWidth - 68f, 28f);
            statusText.raycastTarget = false;
        }

        // ------------------------------------------------------------------ flow

        private IEnumerator Run()
        {
            SetStatus("Contacting the training server...");

            UserDto user = null;
            yield return api.Get<UserDto>("/api/auth/me", value => user = value);

            if (user == null)
            {
                ShowBlocked("Not signed in",
                    "This console shares its session with the web application. Open the simulator in " +
                    "the same browser, sign in there, then reload this page.",
                    "Open the sign-in page", "/");
                yield break;
            }

            headerLeft.text = "CSSIM  //  SECURITY OPERATIONS  //  " + user.username.ToUpperInvariant();
            SetStatus("Loading lab...");

            string requestedLabId = ApiClient.QueryParam("labId");
            LabDto[] labs = null;
            yield return api.GetArray<LabDto>("/api/labs", value => labs = value);

            if (labs == null || labs.Length == 0)
            {
                ShowBlocked("No labs available", api.LastError ?? "The server returned no labs.", null, null);
                yield break;
            }

            lab = ChooseLab(labs, requestedLabId);

            yield return api.Post<AttemptDto>("/api/attempts", new StartAttemptBody(lab.id), value => attempt = value);
            if (attempt == null)
            {
                ShowBlocked("Could not start the lab", api.LastError ?? "The attempt was rejected.", null, null);
                yield break;
            }

            yield return api.GetArray<ScenarioDto>("/api/labs/" + lab.id + "/scenarios", value => scenarios = value);
            if (scenarios == null || scenarios.Length == 0)
            {
                ShowBlocked("This lab has no scenarios", "Add scenarios in the web admin screen first.", null, null);
                yield break;
            }

            // Resuming: the server already knows how far this attempt got.
            index = Mathf.Clamp(attempt.answeredCount, 0, scenarios.Length - 1);
            if (attempt.answeredCount >= scenarios.Length)
            {
                yield return Complete();
                yield break;
            }

            ShowScenario();
        }

        private static LabDto ChooseLab(LabDto[] labs, string requestedId)
        {
            if (!string.IsNullOrEmpty(requestedId))
            {
                foreach (LabDto candidate in labs)
                {
                    if (candidate.id == requestedId)
                    {
                        return candidate;
                    }
                }
            }

            foreach (LabDto candidate in labs)
            {
                if (candidate.title == DefaultLabTitle)
                {
                    return candidate;
                }
            }
            return labs[labs.Length - 1];
        }

        private void ShowScenario()
        {
            ScenarioDto scenario = scenarios[index];

            titleText.text = scenario.title;
            promptText.text = scenario.scenarioText;
            evidenceText.text = FormatEvidence(scenario);
            headerRight.text = "SCENARIO " + (index + 1) + " / " + scenarios.Length +
                "     SCORE " + attempt.score + " / " + attempt.maxScore;
            SetStatus(lab.title + "  |  " + lab.difficulty);

            feedbackArea.gameObject.SetActive(false);
            optionsArea.gameObject.SetActive(true);
            BuildOptions(scenario);
        }

        /// <summary>Lays the evidence out as aligned console rows.</summary>
        private static string FormatEvidence(ScenarioDto scenario)
        {
            if (scenario.evidence == null || scenario.evidence.Length == 0)
            {
                return "<no artifact attached>";
            }

            int widest = 0;
            foreach (EvidenceDto item in scenario.evidence)
            {
                widest = Mathf.Max(widest, item.label != null ? item.label.Length : 0);
            }
            widest = Mathf.Min(widest, 16);

            StringBuilder builder = new StringBuilder();
            foreach (EvidenceDto item in scenario.evidence)
            {
                string label = (item.label ?? string.Empty).PadRight(widest);
                builder.Append("<color=#8FA0C4>").Append(label).Append("</color>   ");
                builder.AppendLine(item.value);
            }
            return builder.ToString();
        }

        private void BuildOptions(ScenarioDto scenario)
        {
            foreach (Transform child in optionsArea)
            {
                Destroy(child.gameObject);
            }

            Color[] accents = { UiKit.Violet, UiKit.Cyan, UiKit.Indigo, UiKit.Pink };
            float y = 0f;
            for (int i = 0; i < scenario.options.Length; i++)
            {
                OptionDto option = scenario.options[i];
                string optionId = option.id;

                Button button = UiKit.OptionButton(optionsArea, option.text, 0f, y,
                    surfaceWidth - 68f, 64f, accents[i % accents.Length]);
                button.onClick.AddListener(() => OnOptionChosen(optionId));
                y += 74f;
            }
        }

        private void OnOptionChosen(string optionId)
        {
            if (busy)
            {
                return;
            }
            busy = true;
            SetStatus("Submitting...");
            StartCoroutine(Submit(optionId));
        }

        private IEnumerator Submit(string optionId)
        {
            ScenarioDto scenario = scenarios[index];
            FeedbackDto feedback = null;

            yield return api.Post<FeedbackDto>(
                "/api/attempts/" + attempt.id + "/responses",
                new SubmitResponseBody(scenario.id, optionId),
                value => feedback = value);

            busy = false;

            if (feedback == null)
            {
                SetStatus("Could not submit: " + (api.LastError ?? "unknown error"));
                yield break;
            }

            attempt.score = feedback.runningScore;
            ShowFeedback(feedback);
        }

        private void ShowFeedback(FeedbackDto feedback)
        {
            optionsArea.gameObject.SetActive(false);
            feedbackArea.gameObject.SetActive(true);

            verdictText.color = feedback.correct ? UiKit.Ok : UiKit.Bad;
            verdictText.text = feedback.correct
                ? "CORRECT  +" + feedback.pointsAwarded + " points"
                : "INCORRECT  +0 points";
            explanationText.text = feedback.explanation;

            headerRight.text = "SCENARIO " + (index + 1) + " / " + scenarios.Length +
                "     SCORE " + feedback.runningScore + " / " + attempt.maxScore;
            SetStatus(feedback.answeredCount + " of " + feedback.totalScenarios + " answered");

            bool last = index + 1 >= scenarios.Length;
            advanceLabel.text = last ? "Finish and see results" : "Next scenario";
            advanceButton.onClick.RemoveAllListeners();
            advanceButton.onClick.AddListener(() =>
            {
                if (last)
                {
                    StartCoroutine(Complete());
                }
                else
                {
                    index++;
                    ShowScenario();
                }
            });
        }

        private IEnumerator Complete()
        {
            SetStatus("Scoring...");
            AttemptResultDto result = null;
            yield return api.Post<AttemptResultDto>("/api/attempts/" + attempt.id + "/complete", null,
                value => result = value);

            if (result == null)
            {
                ShowBlocked("Could not finish the lab", api.LastError ?? "The server rejected the request.", null, null);
                yield break;
            }

            optionsArea.gameObject.SetActive(false);
            feedbackArea.gameObject.SetActive(true);

            titleText.text = result.labTitle + " - complete";
            promptText.text = "Your result has been saved to your training record.";
            evidenceText.text =
                "<color=#8FA0C4>Score       </color>   " + result.score + " / " + result.maxScore + "\n" +
                "<color=#8FA0C4>Percentage  </color>   " + result.percentage + "%\n" +
                "<color=#8FA0C4>Standing    </color>   " + result.performanceBand + "\n" +
                "<color=#8FA0C4>Correct     </color>   " + result.correctCount + " / " + result.totalScenarios;

            verdictText.color = result.percentage >= 75 ? UiKit.Ok : result.percentage >= 50 ? UiKit.Warn : UiKit.Bad;
            verdictText.text = result.percentage + "%   " + result.performanceBand.ToUpperInvariant();
            explanationText.text = "Open the dashboard to review every answer with its explanation, " +
                "or run the lab again to improve on this score.";

            headerRight.text = "COMPLETE     SCORE " + result.score + " / " + result.maxScore;
            SetStatus("Attempt stored.");

            advanceLabel.text = "Open the dashboard";
            advanceButton.onClick.RemoveAllListeners();
            advanceButton.onClick.AddListener(() => Application.OpenURL("/"));
        }

        // ------------------------------------------------------------------ helpers

        private void ShowBlocked(string title, string detail, string buttonCaption, string url)
        {
            titleText.text = title;
            promptText.text = "";
            evidenceText.text = detail;
            optionsArea.gameObject.SetActive(false);
            feedbackArea.gameObject.SetActive(false);
            SetStatus("");

            if (!string.IsNullOrEmpty(buttonCaption))
            {
                feedbackArea.gameObject.SetActive(true);
                verdictText.text = "";
                explanationText.text = "";
                advanceLabel.text = buttonCaption;
                advanceButton.onClick.RemoveAllListeners();
                advanceButton.onClick.AddListener(() => Application.OpenURL(url));
            }
        }

        private void SetStatus(string message)
        {
            if (statusText != null)
            {
                statusText.text = message;
            }
        }
    }
}
