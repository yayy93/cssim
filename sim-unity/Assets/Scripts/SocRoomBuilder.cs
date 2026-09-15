using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>
    /// Builds the control room: geometry, materials, lighting, and the bank of monitors.
    /// Everything is generated from primitives at runtime, so the project carries no
    /// scene assets, prefabs or imported models.
    /// </summary>
    public class SocRoomBuilder
    {
        public ScreenSurface MainScreen { get; private set; }

        public ScreenSurface FeedScreen { get; private set; }

        public ScreenSurface AlertScreen { get; private set; }

        public ScreenSurface MapScreen { get; private set; }

        public ScreenSurface TrafficScreen { get; private set; }

        public Transform Root { get; private set; }

        private Material wallMaterial;
        private Material floorMaterial;
        private Material deskMaterial;
        private Material bezelMaterial;
        private Material trimMaterial;

        public void Build()
        {
            Root = new GameObject("ControlRoom").transform;
            CreateMaterials();
            CreateRoom();
            CreateDesk();
            CreateMonitors();
            CreateLighting();
        }

        /// <summary>
        /// Materials are created from shaders that the build script pins into
        /// "always included shaders", so Shader.Find still resolves them in a player.
        /// </summary>
        private void CreateMaterials()
        {
            wallMaterial = Opaque(new Color(0.055f, 0.065f, 0.105f), 0.85f);
            floorMaterial = Opaque(new Color(0.032f, 0.038f, 0.062f), 0.55f);
            deskMaterial = Opaque(new Color(0.085f, 0.095f, 0.135f), 0.62f);
            bezelMaterial = Opaque(new Color(0.025f, 0.028f, 0.045f), 0.5f);

            trimMaterial = new Material(Shader.Find("Unlit/Color"));
            trimMaterial.color = new Color(0.36f, 0.30f, 0.85f);
        }

        private static Material Opaque(Color color, float smoothness)
        {
            Material material = new Material(Shader.Find("Standard"));
            material.color = color;
            material.SetFloat("_Glossiness", smoothness);
            material.SetFloat("_Metallic", 0.1f);
            return material;
        }

        private GameObject Box(string name, Vector3 position, Vector3 scale, Material material)
        {
            GameObject box = GameObject.CreatePrimitive(PrimitiveType.Cube);
            box.name = name;
            Object.Destroy(box.GetComponent<BoxCollider>());
            box.transform.SetParent(Root, false);
            box.transform.localPosition = position;
            box.transform.localScale = scale;
            box.GetComponent<MeshRenderer>().sharedMaterial = material;
            return box;
        }

        private void CreateRoom()
        {
            const float width = 14f;
            const float depth = 12f;
            const float height = 3.6f;

            Box("Floor", new Vector3(0f, -0.05f, 0f), new Vector3(width, 0.1f, depth), floorMaterial);
            Box("Ceiling", new Vector3(0f, height, 0f), new Vector3(width, 0.1f, depth), wallMaterial);
            Box("WallFront", new Vector3(0f, height / 2f, depth / 2f), new Vector3(width, height, 0.1f), wallMaterial);
            Box("WallBack", new Vector3(0f, height / 2f, -depth / 2f), new Vector3(width, height, 0.1f), wallMaterial);
            Box("WallLeft", new Vector3(-width / 2f, height / 2f, 0f), new Vector3(0.1f, height, depth), wallMaterial);
            Box("WallRight", new Vector3(width / 2f, height / 2f, 0f), new Vector3(0.1f, height, depth), wallMaterial);

            // Emissive trim running along the side walls, picking up the aurora palette.
            Box("TrimLeft", new Vector3(-width / 2f + 0.08f, 2.5f, 0f), new Vector3(0.04f, 0.05f, depth * 0.8f), trimMaterial);
            Box("TrimRight", new Vector3(width / 2f - 0.08f, 2.5f, 0f), new Vector3(0.04f, 0.05f, depth * 0.8f), trimMaterial);
        }

        private void CreateDesk()
        {
            // A shallow horseshoe: one long centre slab with two angled wings.
            Box("DeskCentre", new Vector3(0f, 0.72f, 1.35f), new Vector3(3.4f, 0.07f, 0.9f), deskMaterial);
            Box("DeskLeg", new Vector3(0f, 0.35f, 1.5f), new Vector3(3.0f, 0.7f, 0.06f), deskMaterial);

            GameObject leftWing = Box("DeskLeft", new Vector3(-2.55f, 0.72f, 1.95f), new Vector3(2.2f, 0.07f, 0.9f), deskMaterial);
            leftWing.transform.localEulerAngles = new Vector3(0f, -32f, 0f);

            GameObject rightWing = Box("DeskRight", new Vector3(2.55f, 0.72f, 1.95f), new Vector3(2.2f, 0.07f, 0.9f), deskMaterial);
            rightWing.transform.localEulerAngles = new Vector3(0f, 32f, 0f);

            // A keyboard slab, purely to sell the seated position.
            Box("Keyboard", new Vector3(0f, 0.77f, 1.15f), new Vector3(0.9f, 0.02f, 0.28f), bezelMaterial);
        }

        private void CreateMonitors()
        {
            // The operator sits at negative z looking toward +z. Screens sit at zero yaw so
            // their readable face points back down the -z axis, with the wings angled inward.
            MainScreen = new ScreenSurface("MainScreen", Root,
                new Vector3(0f, 1.78f, 2.15f), Vector3.zero,
                2.5f, 1.4f, UiKit.Violet, bezelMaterial, interactive: true);

            FeedScreen = new ScreenSurface("FeedScreen", Root,
                new Vector3(-2.35f, 1.68f, 2.45f), new Vector3(0f, -26f, 0f),
                1.5f, 0.95f, UiKit.Cyan, bezelMaterial, interactive: false);

            AlertScreen = new ScreenSurface("AlertScreen", Root,
                new Vector3(2.35f, 1.68f, 2.45f), new Vector3(0f, 26f, 0f),
                1.5f, 0.95f, UiKit.Pink, bezelMaterial, interactive: false);

            MapScreen = new ScreenSurface("MapScreen", Root,
                new Vector3(-1.42f, 2.78f, 2.3f), new Vector3(-11f, -12f, 0f),
                1.25f, 0.72f, UiKit.Indigo, bezelMaterial, interactive: false);

            TrafficScreen = new ScreenSurface("TrafficScreen", Root,
                new Vector3(1.42f, 2.78f, 2.3f), new Vector3(-11f, 12f, 0f),
                1.25f, 0.72f, UiKit.Cyan, bezelMaterial, interactive: false);
        }

        private void CreateLighting()
        {
            RenderSettings.ambientMode = UnityEngine.Rendering.AmbientMode.Flat;
            RenderSettings.ambientLight = new Color(0.07f, 0.08f, 0.14f);
            RenderSettings.fog = true;
            RenderSettings.fogMode = FogMode.Exponential;
            RenderSettings.fogColor = UiKit.Ink;
            RenderSettings.fogDensity = 0.045f;

            GameObject keyLight = new GameObject("KeyLight");
            keyLight.transform.SetParent(Root, false);
            keyLight.transform.localPosition = new Vector3(0f, 3.3f, 0f);
            keyLight.transform.localEulerAngles = new Vector3(58f, 20f, 0f);
            Light key = keyLight.AddComponent<Light>();
            key.type = LightType.Directional;
            key.color = new Color(0.55f, 0.60f, 0.95f);
            key.intensity = 0.28f;

            GameObject rim = new GameObject("RimLight");
            rim.transform.SetParent(Root, false);
            rim.transform.localPosition = new Vector3(0f, 2.4f, -2.2f);
            Light rimLight = rim.AddComponent<Light>();
            rimLight.type = LightType.Point;
            rimLight.color = UiKit.Violet;
            rimLight.range = 9f;
            rimLight.intensity = 0.7f;
        }
    }
}
