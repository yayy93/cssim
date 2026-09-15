using UnityEngine;
using UnityEngine.UI;

namespace Cssim.Sim
{
    /// <summary>
    /// One monitor in the control room: a physical bezel plus a world-space canvas that
    /// acts as its display surface, and a light so the screen actually illuminates the room.
    /// </summary>
    public class ScreenSurface
    {
        /// <summary>Canvas pixels per world unit. Higher means crisper text on the panel.</summary>
        private const float PixelsPerUnit = 700f;

        public GameObject Root { get; private set; }

        public RectTransform Surface { get; private set; }

        public Canvas Canvas { get; private set; }

        public ScreenSurface(string name, Transform parent, Vector3 position, Vector3 eulerAngles,
            float width, float height, Color glow, Material bezelMaterial, bool interactive)
        {
            Root = new GameObject(name);
            Root.transform.SetParent(parent, false);
            Root.transform.localPosition = position;
            Root.transform.localEulerAngles = eulerAngles;

            // Bezel: a thin box slightly larger than the display area.
            GameObject bezel = GameObject.CreatePrimitive(PrimitiveType.Cube);
            bezel.name = "Bezel";
            Object.Destroy(bezel.GetComponent<BoxCollider>());
            bezel.transform.SetParent(Root.transform, false);
            bezel.transform.localScale = new Vector3(width + 0.06f, height + 0.06f, 0.04f);
            // A uGUI canvas is read from its -z side, so the screens face the operator at
            // zero rotation and the bezel belongs behind the display, at positive z.
            bezel.transform.localPosition = new Vector3(0f, 0f, 0.03f);
            bezel.GetComponent<MeshRenderer>().sharedMaterial = bezelMaterial;

            // Display: a world-space canvas sized in pixels, scaled down to world units.
            GameObject canvasObject = new GameObject("Display", typeof(RectTransform));
            canvasObject.transform.SetParent(Root.transform, false);

            Canvas = canvasObject.AddComponent<Canvas>();
            Canvas.renderMode = RenderMode.WorldSpace;

            Surface = (RectTransform)canvasObject.transform;
            Surface.sizeDelta = new Vector2(width * PixelsPerUnit, height * PixelsPerUnit);
            Surface.localScale = Vector3.one / PixelsPerUnit;
            Surface.localPosition = Vector3.zero;

            canvasObject.AddComponent<CanvasScaler>().dynamicPixelsPerUnit = 3f;
            if (interactive)
            {
                canvasObject.AddComponent<GraphicRaycaster>();
            }

            // The screen's own backdrop.
            Image backdrop = UiKit.Block("Backdrop", Surface, UiKit.Panel);
            UiKit.Fill(backdrop.rectTransform, 0f, 0f, 0f, 0f);
            backdrop.raycastTarget = false;

            // A coloured glow so each station reads as a distinct instrument.
            GameObject lightObject = new GameObject("Glow");
            lightObject.transform.SetParent(Root.transform, false);
            // The room is on the -z side of the screen, which is where the glow belongs.
            lightObject.transform.localPosition = new Vector3(0f, 0f, -0.6f);
            Light light = lightObject.AddComponent<Light>();
            light.type = LightType.Point;
            light.color = glow;
            light.range = 4.2f;
            light.intensity = 1.15f;
        }

        /// <summary>The area inside the screen's margin, where content is laid out.</summary>
        public RectTransform Content(float padding)
        {
            RectTransform content = UiKit.Rect("Content", Surface);
            UiKit.Fill(content, padding, padding, padding, padding);
            return content;
        }
    }
}
