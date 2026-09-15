using UnityEngine;
using UnityEngine.UI;

namespace Cssim.Sim
{
    /// <summary>
    /// The final floor: an open chamber with the sentinel at the far end. Correct answers
    /// damage it, wrong answers let it hit back.
    /// </summary>
    public class BossArena
    {
        private const float ArenaSize = 26f;

        public Transform Root { get; private set; }

        public Vector3 StartPosition { get; private set; }

        public Vector3 BossPosition { get; private set; }

        public int Hp { get; private set; } = GameConfig.BossMaxHp;

        public bool Defeated => Hp <= 0;

        private GameObject core;
        private Image hpFill;
        private Text hpLabel;

        public void Build()
        {
            Root = new GameObject("BossArena").transform;

            StartPosition = new Vector3(0f, 0.1f, -ArenaSize * 0.4f);
            BossPosition = new Vector3(0f, 2.6f, ArenaSize * 0.32f);

            BuildRoom();
            BuildBoss();
            BuildHealthBar();
            BuildLighting();
        }

        public void Destroy()
        {
            if (Root != null)
            {
                Object.Destroy(Root.gameObject);
                Root = null;
            }
        }

        public void Reset()
        {
            Hp = GameConfig.BossMaxHp;
            UpdateHealthBar();
        }

        /// <summary>Applies a hit and returns the damage actually dealt.</summary>
        public int TakeDamage(int amount)
        {
            int dealt = Mathf.Min(amount, Hp);
            Hp -= dealt;
            UpdateHealthBar();
            return dealt;
        }

        private GameObject Box(string name, Vector3 position, Vector3 scale, Material material, bool collide)
        {
            GameObject box = GameObject.CreatePrimitive(PrimitiveType.Cube);
            box.name = name;
            box.transform.SetParent(Root, false);
            box.transform.localPosition = position;
            box.transform.localScale = scale;
            box.GetComponent<MeshRenderer>().sharedMaterial = material;
            if (!collide)
            {
                Object.Destroy(box.GetComponent<BoxCollider>());
            }
            return box;
        }

        private void BuildRoom()
        {
            Box("Floor", new Vector3(0f, -0.1f, 0f), new Vector3(ArenaSize, 0.2f, ArenaSize),
                GameMaterials.Floor, true);
            Box("Ceiling", new Vector3(0f, 7f, 0f), new Vector3(ArenaSize, 0.2f, ArenaSize),
                GameMaterials.Ceiling, false);

            float half = ArenaSize * 0.5f;
            Box("WallN", new Vector3(0f, 3.5f, half), new Vector3(ArenaSize, 7f, 0.4f), GameMaterials.Wall, true);
            Box("WallS", new Vector3(0f, 3.5f, -half), new Vector3(ArenaSize, 7f, 0.4f), GameMaterials.Wall, true);
            Box("WallE", new Vector3(half, 3.5f, 0f), new Vector3(0.4f, 7f, ArenaSize), GameMaterials.Wall, true);
            Box("WallW", new Vector3(-half, 3.5f, 0f), new Vector3(0.4f, 7f, ArenaSize), GameMaterials.Wall, true);

            // Light strips converging on the sentinel.
            for (int i = -1; i <= 1; i += 2)
            {
                Box("Strip", new Vector3(i * 5.5f, 6.7f, 2f), new Vector3(0.25f, 0.08f, 16f),
                    GameMaterials.Glow(UiKit.Violet), false);
            }
        }

        private void BuildBoss()
        {
            core = new GameObject("Sentinel");
            core.transform.SetParent(Root, false);
            core.transform.localPosition = BossPosition;

            Material shell = GameMaterials.Translucent(new Color(1f, 0.35f, 0.55f, 0.55f),
                new Color(0.9f, 0.15f, 0.35f));
            Material inner = GameMaterials.Glow(new Color(1f, 0.55f, 0.75f));

            GameObject outer = GameObject.CreatePrimitive(PrimitiveType.Cube);
            outer.name = "Shell";
            outer.transform.SetParent(core.transform, false);
            outer.transform.localScale = new Vector3(3.4f, 3.4f, 3.4f);
            outer.transform.localRotation = Quaternion.Euler(35f, 45f, 15f);
            outer.GetComponent<MeshRenderer>().sharedMaterial = shell;
            Object.Destroy(outer.GetComponent<BoxCollider>());
            outer.AddComponent<Spinner>();

            GameObject heart = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            heart.name = "Core";
            heart.transform.SetParent(core.transform, false);
            heart.transform.localScale = new Vector3(1.5f, 1.5f, 1.5f);
            heart.GetComponent<MeshRenderer>().sharedMaterial = inner;
            Object.Destroy(heart.GetComponent<SphereCollider>());

            GameObject glow = new GameObject("BossGlow");
            glow.transform.SetParent(core.transform, false);
            Light light = glow.AddComponent<Light>();
            light.type = LightType.Point;
            light.color = new Color(1f, 0.4f, 0.55f);
            light.range = 22f;
            light.intensity = 3f;
        }

        private void BuildHealthBar()
        {
            GameObject canvasObject = new GameObject("BossHealth", typeof(RectTransform));
            canvasObject.transform.SetParent(Root, false);
            canvasObject.transform.localPosition = BossPosition + new Vector3(0f, 3.4f, 0f);

            Canvas canvas = canvasObject.AddComponent<Canvas>();
            canvas.renderMode = RenderMode.WorldSpace;

            RectTransform surface = (RectTransform)canvasObject.transform;
            surface.sizeDelta = new Vector2(900f, 150f);
            surface.localScale = Vector3.one / 110f;

            Text name = UiKit.Label("Name", surface, "FIREWALL SENTINEL", 34, UiKit.Bad,
                TextAnchor.UpperCenter, FontStyle.Bold);
            UiKit.Place(name.rectTransform, 0f, 0f, 900f, 44f);
            name.raycastTarget = false;

            Image track = UiKit.Block("Track", surface, new Color(1f, 1f, 1f, 0.15f));
            UiKit.Place(track.rectTransform, 0f, 56f, 900f, 34f);
            track.raycastTarget = false;

            hpFill = UiKit.Block("Fill", track.transform, UiKit.Bad);
            hpFill.rectTransform.anchorMin = new Vector2(0f, 0f);
            hpFill.rectTransform.anchorMax = new Vector2(0f, 1f);
            hpFill.rectTransform.pivot = new Vector2(0f, 0.5f);
            hpFill.rectTransform.anchoredPosition = Vector2.zero;
            hpFill.rectTransform.sizeDelta = new Vector2(900f, 0f);
            hpFill.raycastTarget = false;

            hpLabel = UiKit.Label("Hp", surface, "", 26, UiKit.TextBright, TextAnchor.UpperCenter);
            UiKit.Place(hpLabel.rectTransform, 0f, 98f, 900f, 34f);
            hpLabel.raycastTarget = false;

            UpdateHealthBar();
        }

        private void UpdateHealthBar()
        {
            if (hpFill == null)
            {
                return;
            }
            float ratio = Mathf.Clamp01(Hp / (float)GameConfig.BossMaxHp);
            hpFill.rectTransform.sizeDelta = new Vector2(900f * ratio, 0f);
            hpLabel.text = Hp + " / " + GameConfig.BossMaxHp;
        }

        private void BuildLighting()
        {
            RenderSettings.ambientLight = new Color(0.07f, 0.05f, 0.09f);
            RenderSettings.fogDensity = 0.022f;
        }
    }
}
