using System;
using UnityEngine;
using UnityEngine.UI;

namespace Cssim.Sim
{
    /// <summary>
    /// The screen-space overlay: score and level along the top, health and lives, the
    /// transition banner, and the end-of-run screen.
    /// </summary>
    public class GameHud : MonoBehaviour
    {
        private const int LivesShown = GameConfig.StartingLives;

        private RectTransform root;
        private RectTransform topBar;
        private Text scoreText;
        private Text levelText;
        private Text keyText;
        private Text hpText;
        private Image hpFill;
        private Image[] lifePips;
        private Text hintText;

        private RectTransform banner;
        private Text bannerText;
        private float bannerUntil;

        private RectTransform endScreen;
        private Text endScoreText;
        private Text endTitleText;
        private Text endDetailText;
        private Button retryButton;

        public Canvas Canvas { get; private set; }

        public void Build(Transform parent)
        {
            GameObject canvasObject = new GameObject("Hud", typeof(RectTransform));
            canvasObject.transform.SetParent(parent, false);

            Canvas = canvasObject.AddComponent<Canvas>();
            Canvas.renderMode = RenderMode.ScreenSpaceOverlay;
            Canvas.sortingOrder = 10;

            CanvasScaler scaler = canvasObject.AddComponent<CanvasScaler>();
            scaler.uiScaleMode = CanvasScaler.ScaleMode.ScaleWithScreenSize;
            scaler.referenceResolution = new Vector2(1920f, 1080f);
            scaler.matchWidthOrHeight = 0.5f;
            canvasObject.AddComponent<GraphicRaycaster>();

            root = (RectTransform)canvasObject.transform;

            BuildTopBar();
            BuildReticle();
            BuildHint();
            BuildBanner();
            BuildEndScreen();
        }

        // ------------------------------------------------------------------ top bar

        private void BuildTopBar()
        {
            Image bar = UiKit.Block("TopBar", root, new Color(0.03f, 0.04f, 0.075f, 0.82f));
            topBar = bar.rectTransform;
            bar.rectTransform.anchorMin = new Vector2(0f, 1f);
            bar.rectTransform.anchorMax = new Vector2(1f, 1f);
            bar.rectTransform.pivot = new Vector2(0.5f, 1f);
            bar.rectTransform.anchoredPosition = Vector2.zero;
            bar.rectTransform.sizeDelta = new Vector2(0f, 92f);
            bar.raycastTarget = false;

            Image accent = UiKit.Block("TopAccent", bar.transform, UiKit.Violet);
            accent.rectTransform.anchorMin = new Vector2(0f, 0f);
            accent.rectTransform.anchorMax = new Vector2(1f, 0f);
            accent.rectTransform.pivot = new Vector2(0.5f, 0f);
            accent.rectTransform.sizeDelta = new Vector2(0f, 3f);
            accent.raycastTarget = false;

            levelText = Anchored("Level", bar.transform, "LEVEL 1", 26, UiKit.TextDim,
                TextAnchor.MiddleLeft, new Vector2(0f, 0.5f), new Vector2(34f, 14f), new Vector2(520f, 40f));
            keyText = Anchored("Key", bar.transform, "KEY: not found", 20, UiKit.TextDim,
                TextAnchor.MiddleLeft, new Vector2(0f, 0.5f), new Vector2(34f, -20f), new Vector2(520f, 32f));

            // Score sits centre-top: it is the number the run is judged on.
            scoreText = Anchored("Score", bar.transform, "0", 46, UiKit.TextBright,
                TextAnchor.MiddleCenter, new Vector2(0.5f, 0.5f), new Vector2(0f, 6f), new Vector2(520f, 56f));
            scoreText.fontStyle = FontStyle.Bold;
            Anchored("ScoreLabel", bar.transform, "SCORE", 16, UiKit.TextDim,
                TextAnchor.MiddleCenter, new Vector2(0.5f, 0.5f), new Vector2(0f, -30f), new Vector2(520f, 24f));

            // Health and lives on the right.
            hpText = Anchored("HpLabel", bar.transform, "100 / 100", 20, UiKit.TextDim,
                TextAnchor.MiddleRight, new Vector2(1f, 0.5f), new Vector2(-34f, 20f), new Vector2(320f, 28f));

            Image hpTrack = UiKit.Block("HpTrack", bar.transform, new Color(1f, 1f, 1f, 0.12f));
            hpTrack.rectTransform.anchorMin = new Vector2(1f, 0.5f);
            hpTrack.rectTransform.anchorMax = new Vector2(1f, 0.5f);
            hpTrack.rectTransform.pivot = new Vector2(1f, 0.5f);
            hpTrack.rectTransform.anchoredPosition = new Vector2(-34f, -6f);
            hpTrack.rectTransform.sizeDelta = new Vector2(300f, 14f);
            hpTrack.raycastTarget = false;

            hpFill = UiKit.Block("HpFill", hpTrack.transform, UiKit.Ok);
            hpFill.rectTransform.anchorMin = new Vector2(0f, 0f);
            hpFill.rectTransform.anchorMax = new Vector2(0f, 1f);
            hpFill.rectTransform.pivot = new Vector2(0f, 0.5f);
            hpFill.rectTransform.anchoredPosition = Vector2.zero;
            hpFill.rectTransform.sizeDelta = new Vector2(300f, 0f);
            hpFill.raycastTarget = false;

            lifePips = new Image[LivesShown];
            for (int i = 0; i < LivesShown; i++)
            {
                Image pip = UiKit.Block("Life" + i, bar.transform, UiKit.Bad);
                pip.rectTransform.anchorMin = new Vector2(1f, 0.5f);
                pip.rectTransform.anchorMax = new Vector2(1f, 0.5f);
                pip.rectTransform.pivot = new Vector2(1f, 0.5f);
                pip.rectTransform.anchoredPosition = new Vector2(-34f - i * 26f, -30f);
                pip.rectTransform.sizeDelta = new Vector2(18f, 18f);
                pip.raycastTarget = false;
                lifePips[i] = pip;
            }
        }

        private static Text Anchored(string name, Transform parent, string value, int size, Color color,
            TextAnchor align, Vector2 anchor, Vector2 offset, Vector2 sizeDelta)
        {
            Text text = UiKit.Label(name, parent, value, size, color, align);
            RectTransform rect = text.rectTransform;
            rect.anchorMin = anchor;
            rect.anchorMax = anchor;
            rect.pivot = new Vector2(anchor.x, 0.5f);
            rect.anchoredPosition = offset;
            rect.sizeDelta = sizeDelta;
            text.raycastTarget = false;
            return text;
        }

        private void BuildReticle()
        {
            Image dot = UiKit.Block("Reticle", root, new Color(1f, 1f, 1f, 0.55f));
            dot.rectTransform.anchorMin = new Vector2(0.5f, 0.5f);
            dot.rectTransform.anchorMax = new Vector2(0.5f, 0.5f);
            dot.rectTransform.sizeDelta = new Vector2(5f, 5f);
            dot.raycastTarget = false;
        }

        private void BuildHint()
        {
            hintText = UiKit.Label("Hint", root, "", 22, UiKit.TextDim, TextAnchor.LowerCenter);
            hintText.rectTransform.anchorMin = new Vector2(0.5f, 0f);
            hintText.rectTransform.anchorMax = new Vector2(0.5f, 0f);
            hintText.rectTransform.pivot = new Vector2(0.5f, 0f);
            hintText.rectTransform.anchoredPosition = new Vector2(0f, 46f);
            hintText.rectTransform.sizeDelta = new Vector2(1400f, 40f);
            hintText.raycastTarget = false;
        }

        private void BuildBanner()
        {
            banner = UiKit.Rect("Banner", root);
            banner.anchorMin = new Vector2(0.5f, 0.5f);
            banner.anchorMax = new Vector2(0.5f, 0.5f);
            banner.anchoredPosition = new Vector2(0f, 190f);
            banner.sizeDelta = new Vector2(1200f, 96f);

            bannerText = UiKit.Label("BannerText", banner, "", 44, UiKit.TextBright,
                TextAnchor.MiddleCenter, FontStyle.Bold);
            UiKit.Fill(bannerText.rectTransform, 0f, 0f, 0f, 0f);
            bannerText.raycastTarget = false;
            banner.gameObject.SetActive(false);
        }

        // ------------------------------------------------------------------ end screen

        private void BuildEndScreen()
        {
            endScreen = UiKit.Rect("EndScreen", root);
            UiKit.Fill(endScreen, 0f, 0f, 0f, 0f);

            Image shade = UiKit.Block("Shade", endScreen, new Color(0.02f, 0.025f, 0.05f, 0.93f));
            UiKit.Fill(shade.rectTransform, 0f, 0f, 0f, 0f);

            // Total score at the top of the screen.
            endTitleText = Anchored("EndTitle", endScreen, "", 40, UiKit.TextDim,
                TextAnchor.UpperCenter, new Vector2(0.5f, 1f), new Vector2(0f, -120f), new Vector2(1400f, 56f));
            endTitleText.fontStyle = FontStyle.Bold;

            endScoreText = Anchored("EndScore", endScreen, "0", 132, UiKit.TextBright,
                TextAnchor.UpperCenter, new Vector2(0.5f, 1f), new Vector2(0f, -196f), new Vector2(1400f, 170f));
            endScoreText.fontStyle = FontStyle.Bold;

            Anchored("EndScoreLabel", endScreen, "TOTAL SCORE", 24, UiKit.TextDim,
                TextAnchor.UpperCenter, new Vector2(0.5f, 1f), new Vector2(0f, -368f), new Vector2(1400f, 32f));

            endDetailText = Anchored("EndDetail", endScreen, "", 26, UiKit.TextDim,
                TextAnchor.UpperCenter, new Vector2(0.5f, 0.5f), new Vector2(0f, 0f), new Vector2(1200f, 140f));

            // Retry sits at the bottom.
            retryButton = UiKit.OptionButton(endScreen, "Retry", 0f, 0f, 340f, 78f, UiKit.Violet);
            RectTransform rect = retryButton.GetComponent<RectTransform>();
            rect.anchorMin = new Vector2(0.5f, 0f);
            rect.anchorMax = new Vector2(0.5f, 0f);
            rect.pivot = new Vector2(0.5f, 0f);
            rect.anchoredPosition = new Vector2(0f, 120f);
            rect.sizeDelta = new Vector2(340f, 78f);
            Text caption = retryButton.GetComponentInChildren<Text>();
            caption.alignment = TextAnchor.MiddleCenter;
            caption.fontSize = 30;

            endScreen.gameObject.SetActive(false);
        }

        // ------------------------------------------------------------------ updates

        public void SetScore(int score)
        {
            scoreText.text = score.ToString("N0");
        }

        public void SetLevel(int level, bool boss)
        {
            levelText.text = boss ? "FINAL FLOOR / BOSS" : "LEVEL " + level + " / " + GameConfig.MazeLevels;
        }

        public void SetKey(bool held, bool boss)
        {
            keyText.text = boss ? "" : held ? "KEY: acquired" : "KEY: not found";
            keyText.color = held ? UiKit.Warn : UiKit.TextDim;
        }

        public void SetHealth(int hp, int lives)
        {
            hpText.text = hp + " / " + GameConfig.PlayerMaxHp;
            float ratio = Mathf.Clamp01(hp / (float)GameConfig.PlayerMaxHp);
            hpFill.rectTransform.sizeDelta = new Vector2(300f * ratio, 0f);
            hpFill.color = ratio > 0.5f ? UiKit.Ok : ratio > 0.25f ? UiKit.Warn : UiKit.Bad;

            for (int i = 0; i < lifePips.Length; i++)
            {
                lifePips[i].color = i < lives ? UiKit.Bad : new Color(1f, 1f, 1f, 0.14f);
            }
        }

        public void SetHint(string message)
        {
            hintText.text = message;
        }

        public void ShowBanner(string message, Color color, float seconds = 2.2f)
        {
            bannerText.text = message;
            bannerText.color = color;
            banner.gameObject.SetActive(true);
            bannerUntil = Time.time + seconds;
        }

        public void ShowEnd(string title, Color titleColor, int score, string detail, Action onRetry)
        {
            endTitleText.text = title;
            endTitleText.color = titleColor;
            endScoreText.text = score.ToString("N0");
            endScoreText.color = titleColor;
            endDetailText.text = detail;

            retryButton.onClick.RemoveAllListeners();
            retryButton.onClick.AddListener(() => onRetry());
            topBar.gameObject.SetActive(false);
            hintText.gameObject.SetActive(false);
            endScreen.gameObject.SetActive(true);
            endScreen.SetAsLastSibling();
        }

        public void HideEnd()
        {
            endScreen.gameObject.SetActive(false);
            topBar.gameObject.SetActive(true);
            hintText.gameObject.SetActive(true);
        }

        private void Update()
        {
            if (banner.gameObject.activeSelf && Time.time > bannerUntil)
            {
                banner.gameObject.SetActive(false);
            }
        }
    }
}
