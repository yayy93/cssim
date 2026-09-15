using UnityEngine;
using UnityEngine.UI;

namespace Cssim.Sim
{
    /// <summary>
    /// Small helpers for assembling uGUI by hand. The whole simulation is built in code, so
    /// there are no prefabs or scene assets to keep in sync.
    /// </summary>
    public static class UiKit
    {
        // Palette shared with the web client's aurora theme.
        public static readonly Color Violet = new Color(0.55f, 0.44f, 1f);
        public static readonly Color Cyan = new Color(0.21f, 0.84f, 0.93f);
        public static readonly Color Pink = new Color(1f, 0.50f, 0.75f);
        public static readonly Color Indigo = new Color(0.36f, 0.55f, 1f);
        public static readonly Color Ink = new Color(0.043f, 0.055f, 0.098f);
        public static readonly Color Panel = new Color(0.075f, 0.094f, 0.157f);
        public static readonly Color PanelSoft = new Color(0.11f, 0.135f, 0.22f);
        public static readonly Color TextBright = new Color(0.92f, 0.94f, 1f);
        public static readonly Color TextDim = new Color(0.60f, 0.66f, 0.80f);
        public static readonly Color Ok = new Color(0.33f, 0.88f, 0.63f);
        public static readonly Color Bad = new Color(1f, 0.50f, 0.45f);
        public static readonly Color Warn = new Color(0.96f, 0.78f, 0.42f);

        private static Font cachedFont;

        /// <summary>
        /// The engine's built-in font. Unlike an OS font it is guaranteed to exist in a
        /// WebGL build, where the operating system's fonts are not reachable.
        /// </summary>
        public static Font Font
        {
            get
            {
                if (cachedFont == null)
                {
                    cachedFont = Resources.GetBuiltinResource<Font>("LegacyRuntime.ttf");
                }
                return cachedFont;
            }
        }

        public static RectTransform Rect(string name, Transform parent)
        {
            GameObject go = new GameObject(name, typeof(RectTransform));
            go.transform.SetParent(parent, false);
            return (RectTransform)go.transform;
        }

        /// <summary>A solid block, used for panels, bars and separators.</summary>
        public static Image Block(string name, Transform parent, Color color)
        {
            RectTransform rect = Rect(name, parent);
            Image image = rect.gameObject.AddComponent<Image>();
            image.color = color;
            return image;
        }

        public static Text Label(string name, Transform parent, string value, int size, Color color,
            TextAnchor anchor = TextAnchor.UpperLeft, FontStyle style = FontStyle.Normal)
        {
            RectTransform rect = Rect(name, parent);
            Text text = rect.gameObject.AddComponent<Text>();
            text.font = Font;
            text.text = value;
            text.fontSize = size;
            text.color = color;
            text.alignment = anchor;
            text.fontStyle = style;
            text.horizontalOverflow = HorizontalWrapMode.Wrap;
            text.verticalOverflow = VerticalWrapMode.Truncate;
            text.supportRichText = true;
            return text;
        }

        /// <summary>Stretches a RectTransform to fill its parent with the given padding.</summary>
        public static void Fill(RectTransform rect, float left, float top, float right, float bottom)
        {
            rect.anchorMin = Vector2.zero;
            rect.anchorMax = Vector2.one;
            rect.offsetMin = new Vector2(left, bottom);
            rect.offsetMax = new Vector2(-right, -top);
        }

        /// <summary>Anchors a RectTransform to the top-left corner at a fixed size.</summary>
        public static void Place(RectTransform rect, float x, float y, float width, float height)
        {
            rect.anchorMin = new Vector2(0f, 1f);
            rect.anchorMax = new Vector2(0f, 1f);
            rect.pivot = new Vector2(0f, 1f);
            rect.anchoredPosition = new Vector2(x, -y);
            rect.sizeDelta = new Vector2(width, height);
        }

        /// <summary>A flat button with a coloured left edge, styled like a console control.</summary>
        public static Button OptionButton(Transform parent, string caption, float x, float y,
            float width, float height, Color accent)
        {
            Image background = Block("Option", parent, PanelSoft);
            Place(background.rectTransform, x, y, width, height);

            Button button = background.gameObject.AddComponent<Button>();
            ColorBlock colors = button.colors;
            colors.normalColor = Color.white;
            colors.highlightedColor = new Color(1.35f, 1.35f, 1.45f);
            colors.pressedColor = new Color(0.8f, 0.8f, 0.9f);
            colors.fadeDuration = 0.08f;
            button.colors = colors;
            button.targetGraphic = background;

            Image edge = Block("Edge", background.transform, accent);
            edge.rectTransform.anchorMin = new Vector2(0f, 0f);
            edge.rectTransform.anchorMax = new Vector2(0f, 1f);
            edge.rectTransform.pivot = new Vector2(0f, 0.5f);
            edge.rectTransform.anchoredPosition = Vector2.zero;
            edge.rectTransform.sizeDelta = new Vector2(5f, 0f);
            edge.raycastTarget = false;

            Text label = Label("Caption", background.transform, caption, 22, TextBright, TextAnchor.MiddleLeft);
            Fill(label.rectTransform, 22f, 6f, 16f, 6f);
            label.raycastTarget = false;

            return button;
        }
    }
}
