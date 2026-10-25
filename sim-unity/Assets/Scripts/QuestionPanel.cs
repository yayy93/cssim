using System;
using System.Collections;
using System.Text;
using UnityEngine;
using UnityEngine.UI;

namespace Cssim.Sim
{
    /// <summary>
    /// The modal that opens at a barrier or during the boss fight. Answers are graded by the
    /// server, so the option that is correct is never present in the client.
    /// </summary>
    public class QuestionPanel : MonoBehaviour
    {
        private const float ReferenceWidth = 1920f;

        private RectTransform root;
        private RectTransform card;
        private Text titleText;
        private Text promptText;
        private Text evidenceText;
        private RectTransform optionsArea;
        private Text verdictText;
        private Text contextText;
        private Text hintText;
        private Button hintButton;
        private Button skipButton;
        private Text skipLabel;

        private ApiClient api;
        private ScenarioDto scenario;
        private Action<bool> onResolved;
        private Action onSkipped;
        private bool busy;

        public bool IsOpen { get; private set; }

        public void Build(Transform parent, ApiClient client)
        {
            api = client;

            GameObject canvasObject = new GameObject("QuestionUi", typeof(RectTransform));
            canvasObject.transform.SetParent(parent, false);

            Canvas canvas = canvasObject.AddComponent<Canvas>();
            canvas.renderMode = RenderMode.ScreenSpaceOverlay;
            canvas.sortingOrder = 20;

            CanvasScaler scaler = canvasObject.AddComponent<CanvasScaler>();
            scaler.uiScaleMode = CanvasScaler.ScaleMode.ScaleWithScreenSize;
            scaler.referenceResolution = new Vector2(ReferenceWidth, 1080f);
            scaler.matchWidthOrHeight = 0.5f;
            canvasObject.AddComponent<GraphicRaycaster>();

            root = (RectTransform)canvasObject.transform;
            UiKit.Fill(root, 0f, 0f, 0f, 0f);

            Image shade = UiKit.Block("Shade", root, new Color(0.02f, 0.025f, 0.05f, 0.86f));
            UiKit.Fill(shade.rectTransform, 0f, 0f, 0f, 0f);

            Image panel = UiKit.Block("Card", root, new Color(0.055f, 0.07f, 0.115f, 0.99f));
            card = panel.rectTransform;
            card.anchorMin = new Vector2(0.5f, 0.5f);
            card.anchorMax = new Vector2(0.5f, 0.5f);
            card.sizeDelta = new Vector2(1280f, 900f);
            card.anchoredPosition = Vector2.zero;

            Image accent = UiKit.Block("Accent", card, UiKit.Bad);
            accent.rectTransform.anchorMin = new Vector2(0f, 1f);
            accent.rectTransform.anchorMax = new Vector2(1f, 1f);
            accent.rectTransform.pivot = new Vector2(0.5f, 1f);
            accent.rectTransform.sizeDelta = new Vector2(0f, 4f);
            accent.raycastTarget = false;

            contextText = UiKit.Label("Context", card, "FIREWALL BARRIER", 20, UiKit.Bad,
                TextAnchor.UpperLeft, FontStyle.Bold);
            UiKit.Place(contextText.rectTransform, 40f, 30f, 1200f, 26f);

            titleText = UiKit.Label("Title", card, "", 38, UiKit.TextBright, TextAnchor.UpperLeft, FontStyle.Bold);
            UiKit.Place(titleText.rectTransform, 40f, 62f, 1200f, 50f);

            promptText = UiKit.Label("Prompt", card, "", 23, UiKit.TextDim);
            UiKit.Place(promptText.rectTransform, 40f, 116f, 1200f, 64f);

            Image evidencePanel = UiKit.Block("Evidence", card, new Color(0.028f, 0.036f, 0.062f));
            UiKit.Place(evidencePanel.rectTransform, 40f, 186f, 1200f, 250f);
            evidencePanel.raycastTarget = false;

            Image evidenceEdge = UiKit.Block("EvidenceEdge", evidencePanel.transform, UiKit.Cyan);
            evidenceEdge.rectTransform.anchorMin = new Vector2(0f, 0f);
            evidenceEdge.rectTransform.anchorMax = new Vector2(0f, 1f);
            evidenceEdge.rectTransform.pivot = new Vector2(0f, 0.5f);
            evidenceEdge.rectTransform.sizeDelta = new Vector2(4f, 0f);
            evidenceEdge.raycastTarget = false;

            evidenceText = UiKit.Label("EvidenceText", evidencePanel.transform, "", 20, UiKit.TextBright);
            UiKit.Fill(evidenceText.rectTransform, 26f, 16f, 20f, 12f);
            evidenceText.lineSpacing = 1.25f;
            evidenceText.raycastTarget = false;

            optionsArea = UiKit.Rect("Options", card);
            UiKit.Place(optionsArea, 40f, 452f, 1200f, 290f);

            // Hidden until asked for, so the hint never pre-empts someone's own reading.
            hintText = UiKit.Label("Hint", card, "", 20, UiKit.Warn, TextAnchor.UpperLeft);
            UiKit.Place(hintText.rectTransform, 40f, 748f, 1200f, 56f);
            hintText.raycastTarget = false;

            hintButton = UiKit.OptionButton(card, "Hint", 40f, 812f, 230f, 48f, UiKit.Warn);
            hintButton.onClick.AddListener(ShowHint);

            skipButton = UiKit.OptionButton(card, "Skip this question", 286f, 812f, 330f, 48f, UiKit.Indigo);
            skipButton.onClick.AddListener(Skip);
            skipLabel = skipButton.GetComponentInChildren<Text>();

            verdictText = UiKit.Label("Verdict", card, "", 24, UiKit.TextDim, TextAnchor.LowerLeft);
            UiKit.Place(verdictText.rectTransform, 640f, 812f, 600f, 48f);

            root.gameObject.SetActive(false);
        }

        /// <summary>
        /// Opens a question. <paramref name="resolved"/> reports whether it was answered
        /// correctly; the caller decides what a right or wrong answer costs.
        /// </summary>
        public void Ask(ScenarioDto next, string context, Color accent, Action<bool> resolved,
            int skipsLeft = 0, Action skipped = null)
        {
            scenario = next;
            onResolved = resolved;
            onSkipped = skipped;
            busy = false;
            IsOpen = true;

            hintText.text = "";
            hintButton.gameObject.SetActive(true);

            // Skipping is only offered when there is something to spend and somewhere to
            // spend it: the boss floor passes no handler, because retreating from the boss
            // is not a thing the fiction allows.
            bool canSkip = skipped != null && skipsLeft > 0;
            skipButton.gameObject.SetActive(canSkip);
            if (canSkip)
            {
                skipLabel.text = "Skip this question  (" + skipsLeft + " left)";
            }

            contextText.text = context;
            contextText.color = accent;
            titleText.text = scenario.title;
            promptText.text = scenario.scenarioText;
            evidenceText.text = FormatEvidence(scenario);
            verdictText.text = "";

            BuildOptions();
            root.gameObject.SetActive(true);
        }

        public void Close()
        {
            IsOpen = false;
            root.gameObject.SetActive(false);
        }

        /// <summary>
        /// Shows the technique hint for this kind of question. Costs nothing, because it
        /// names where to look rather than what the answer is.
        /// </summary>
        private void ShowHint()
        {
            if (busy)
            {
                return;
            }
            hintText.text = Hints.ForType(scenario != null ? scenario.type : null);
            hintButton.gameObject.SetActive(false);
        }

        /// <summary>Hands the question back unanswered, for the caller to replace.</summary>
        private void Skip()
        {
            if (busy || onSkipped == null)
            {
                return;
            }
            busy = true;
            Action skipped = onSkipped;
            onSkipped = null;
            skipped();
        }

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
                builder.Append("<color=#8FA0C4>").Append((item.label ?? string.Empty).PadRight(widest))
                    .Append("</color>   ").AppendLine(item.value);
            }
            return builder.ToString();
        }

        private void BuildOptions()
        {
            foreach (Transform child in optionsArea)
            {
                Destroy(child.gameObject);
            }

            Color[] accents = { UiKit.Violet, UiKit.Cyan, UiKit.Indigo, UiKit.Pink };
            float y = 0f;
            for (int i = 0; i < scenario.options.Length; i++)
            {
                string optionId = scenario.options[i].id;
                Button button = UiKit.OptionButton(optionsArea, scenario.options[i].text, 0f, y,
                    1200f, 58f, accents[i % accents.Length]);
                button.onClick.AddListener(() => Choose(optionId));
                y += 68f;
            }
        }

        private void Choose(string optionId)
        {
            if (busy)
            {
                return;
            }
            busy = true;
            verdictText.color = UiKit.TextDim;
            verdictText.text = "Checking...";
            StartCoroutine(Submit(optionId));
        }

        private IEnumerator Submit(string optionId)
        {
            AnswerCheckDto verdict = null;
            yield return api.Post<AnswerCheckDto>(
                "/api/scenarios/" + scenario.id + "/answer",
                new AnswerCheckBody(optionId),
                value => verdict = value);

            if (verdict == null)
            {
                verdictText.color = UiKit.Bad;
                verdictText.text = api.LastError ?? "Could not reach the server.";
                busy = false;
                yield break;
            }

            verdictText.color = verdict.correct ? UiKit.Ok : UiKit.Bad;
            verdictText.text = verdict.correct
                ? "CORRECT  +" + GameConfig.PointsPerCorrect + " points"
                : "INCORRECT  -" + GameConfig.WrongAnswerDamage + " HP";

            // Leave the verdict up briefly so it registers before the world resumes.
            yield return new WaitForSeconds(verdict.correct ? 0.75f : 1.25f);

            Action<bool> callback = onResolved;
            onResolved = null;
            callback?.Invoke(verdict.correct);
        }
    }
}
