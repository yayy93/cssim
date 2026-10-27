using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>
    /// The furniture of a working floor, assembled from primitives at runtime like the rest
    /// of the level. Every prop is built around its own origin standing on the floor and
    /// facing +z, so a caller only has to supply a position and a yaw.
    ///
    /// Footprints are kept under about 1.2m deep. A corridor cell is 4.5m, so a prop pushed
    /// against a wall never narrows the route enough to trap the player.
    /// </summary>
    public static class OfficeProps
    {
        private static Material surface;
        private static Material frame;
        private static Material fabric;
        private static Material panel;
        private static Material screenOff;
        private static Material plastic;
        private static Material foliage;

        private static Material Surface => surface ??= GameMaterials.Metal(new Color(0.72f, 0.68f, 0.60f), 0.3f, 0.0f);

        private static Material Frame => frame ??= GameMaterials.Metal(new Color(0.26f, 0.27f, 0.30f), 0.45f, 0.5f);

        private static Material Fabric => fabric ??= GameMaterials.Metal(new Color(0.22f, 0.26f, 0.34f), 0.08f, 0.0f);

        private static Material Panel => panel ??= GameMaterials.Metal(new Color(0.46f, 0.50f, 0.56f), 0.12f, 0.0f);

        private static Material ScreenOff => screenOff ??= GameMaterials.Metal(new Color(0.05f, 0.06f, 0.08f), 0.75f, 0.2f);

        private static Material Plastic => plastic ??= GameMaterials.Metal(new Color(0.82f, 0.83f, 0.85f), 0.4f, 0.0f);

        private static Material Foliage => foliage ??= GameMaterials.Metal(new Color(0.18f, 0.40f, 0.22f), 0.2f, 0.0f);

        /// <summary>Every prop kind that <see cref="Build"/> can place.</summary>
        public enum Kind
        {
            Desk,
            Cabinet,
            Partition,
            Plant,
            Cooler,
            Whiteboard,
        }

        /// <summary>Builds one prop, parented to <paramref name="parent"/>, standing at <paramref name="position"/>.</summary>
        public static GameObject Build(Kind kind, Transform parent, Vector3 position, float yaw, System.Random random)
        {
            GameObject root = new GameObject("Prop" + kind);
            root.transform.SetParent(parent, false);
            root.transform.localPosition = position;
            root.transform.localRotation = Quaternion.Euler(0f, yaw, 0f);

            switch (kind)
            {
                case Kind.Desk: BuildDesk(root.transform, random); break;
                case Kind.Cabinet: BuildCabinet(root.transform); break;
                case Kind.Partition: BuildPartition(root.transform); break;
                case Kind.Plant: BuildPlant(root.transform, random); break;
                case Kind.Cooler: BuildCooler(root.transform); break;
                case Kind.Whiteboard: BuildWhiteboard(root.transform); break;
            }
            return root;
        }

        // ------------------------------------------------------------------ parts

        private static GameObject Part(Transform parent, PrimitiveType type, string name,
            Vector3 position, Vector3 scale, Material material, bool collide = false)
        {
            GameObject part = GameObject.CreatePrimitive(type);
            part.name = name;
            part.transform.SetParent(parent, false);
            part.transform.localPosition = position;
            part.transform.localScale = scale;
            part.GetComponent<MeshRenderer>().sharedMaterial = material;
            if (!collide)
            {
                Object.Destroy(part.GetComponent<Collider>());
            }
            return part;
        }

        /// <summary>A desk with a monitor, and sometimes a second one, plus a chair tucked in.</summary>
        private static void BuildDesk(Transform root, System.Random random)
        {
            Part(root, PrimitiveType.Cube, "Top", new Vector3(0f, 0.74f, 0f), new Vector3(1.9f, 0.05f, 0.78f), Surface, true);
            Part(root, PrimitiveType.Cube, "LegL", new Vector3(-0.88f, 0.37f, 0f), new Vector3(0.06f, 0.72f, 0.70f), Frame);
            Part(root, PrimitiveType.Cube, "LegR", new Vector3(0.88f, 0.37f, 0f), new Vector3(0.06f, 0.72f, 0.70f), Frame);
            Part(root, PrimitiveType.Cube, "Modesty", new Vector3(0f, 0.52f, -0.34f), new Vector3(1.74f, 0.34f, 0.03f), Frame);

            int monitors = random.NextDouble() < 0.4 ? 2 : 1;
            for (int i = 0; i < monitors; i++)
            {
                float x = monitors == 1 ? 0f : (i == 0 ? -0.46f : 0.46f);
                Part(root, PrimitiveType.Cube, "Stand", new Vector3(x, 0.82f, -0.18f), new Vector3(0.05f, 0.11f, 0.05f), Frame);
                Part(root, PrimitiveType.Cube, "Foot", new Vector3(x, 0.775f, -0.18f), new Vector3(0.26f, 0.015f, 0.16f), Frame);
                // Screens are dark: a lit screen in every cell turns the maze into a disco.
                Part(root, PrimitiveType.Cube, "Screen", new Vector3(x, 1.06f, -0.17f), new Vector3(0.62f, 0.37f, 0.03f), ScreenOff);
                Part(root, PrimitiveType.Cube, "Bezel", new Vector3(x, 1.06f, -0.19f), new Vector3(0.66f, 0.41f, 0.02f), Frame);
            }

            Part(root, PrimitiveType.Cube, "Keyboard", new Vector3(0f, 0.775f, 0.12f), new Vector3(0.52f, 0.02f, 0.17f), Frame);
            BuildChair(root, new Vector3(0f, 0f, 0.62f));
        }

        private static void BuildChair(Transform root, Vector3 offset)
        {
            Part(root, PrimitiveType.Cube, "Seat", offset + new Vector3(0f, 0.46f, 0f), new Vector3(0.48f, 0.08f, 0.46f), Fabric);
            Part(root, PrimitiveType.Cube, "Back", offset + new Vector3(0f, 0.74f, 0.21f), new Vector3(0.46f, 0.52f, 0.07f), Fabric);
            Part(root, PrimitiveType.Cylinder, "Post", offset + new Vector3(0f, 0.22f, 0f), new Vector3(0.06f, 0.22f, 0.06f), Frame);
            for (int i = 0; i < 5; i++)
            {
                float angle = i * Mathf.PI * 2f / 5f;
                Vector3 arm = new Vector3(Mathf.Sin(angle), 0f, Mathf.Cos(angle)) * 0.19f;
                Part(root, PrimitiveType.Cube, "Castor", offset + arm + new Vector3(0f, 0.04f, 0f),
                    new Vector3(0.07f, 0.07f, 0.07f), Frame);
            }
        }

        private static void BuildCabinet(Transform root)
        {
            Part(root, PrimitiveType.Cube, "Body", new Vector3(0f, 0.65f, 0f), new Vector3(0.92f, 1.3f, 0.56f), Panel, true);
            for (int i = 0; i < 3; i++)
            {
                float y = 0.26f + i * 0.40f;
                Part(root, PrimitiveType.Cube, "Drawer", new Vector3(0f, y, -0.29f), new Vector3(0.84f, 0.34f, 0.02f), Frame);
                Part(root, PrimitiveType.Cube, "Handle", new Vector3(0f, y + 0.11f, -0.31f), new Vector3(0.30f, 0.025f, 0.02f), Plastic);
            }
        }

        /// <summary>A fabric screen on feet, the thing that actually makes a floor read as cubicles.</summary>
        private static void BuildPartition(Transform root)
        {
            Part(root, PrimitiveType.Cube, "Screen", new Vector3(0f, 0.82f, 0f), new Vector3(1.7f, 1.5f, 0.06f), Fabric, true);
            Part(root, PrimitiveType.Cube, "Trim", new Vector3(0f, 1.58f, 0f), new Vector3(1.72f, 0.05f, 0.08f), Frame);
            Part(root, PrimitiveType.Cube, "FootL", new Vector3(-0.78f, 0.04f, 0f), new Vector3(0.10f, 0.08f, 0.44f), Frame);
            Part(root, PrimitiveType.Cube, "FootR", new Vector3(0.78f, 0.04f, 0f), new Vector3(0.10f, 0.08f, 0.44f), Frame);
        }

        private static void BuildPlant(Transform root, System.Random random)
        {
            Part(root, PrimitiveType.Cylinder, "Pot", new Vector3(0f, 0.22f, 0f), new Vector3(0.38f, 0.22f, 0.38f), Plastic, true);
            Part(root, PrimitiveType.Cylinder, "Soil", new Vector3(0f, 0.43f, 0f), new Vector3(0.34f, 0.01f, 0.34f), Frame);
            int fronds = 4 + random.Next(3);
            for (int i = 0; i < fronds; i++)
            {
                float angle = i * Mathf.PI * 2f / fronds + (float)random.NextDouble();
                float lean = 0.16f + (float)random.NextDouble() * 0.12f;
                Vector3 tip = new Vector3(Mathf.Sin(angle) * lean, 0.78f + (float)random.NextDouble() * 0.3f, Mathf.Cos(angle) * lean);
                GameObject frond = Part(root, PrimitiveType.Capsule, "Frond", tip, new Vector3(0.14f, 0.30f, 0.14f), Foliage);
                frond.transform.localRotation = Quaternion.Euler(Mathf.Sin(angle) * 26f, 0f, Mathf.Cos(angle) * -26f);
            }
        }

        private static void BuildCooler(Transform root)
        {
            Part(root, PrimitiveType.Cube, "Body", new Vector3(0f, 0.52f, 0f), new Vector3(0.38f, 1.04f, 0.38f), Plastic, true);
            Part(root, PrimitiveType.Cylinder, "Bottle", new Vector3(0f, 1.26f, 0f), new Vector3(0.32f, 0.26f, 0.32f),
                GameMaterials.Translucent(new Color(0.60f, 0.78f, 0.92f, 0.5f), new Color(0.1f, 0.2f, 0.3f)));
            Part(root, PrimitiveType.Cube, "Tap", new Vector3(0f, 0.74f, -0.21f), new Vector3(0.10f, 0.10f, 0.06f), Frame);
        }

        private static void BuildWhiteboard(Transform root)
        {
            Part(root, PrimitiveType.Cube, "Board", new Vector3(0f, 1.55f, 0f), new Vector3(1.9f, 1.1f, 0.04f),
                GameMaterials.Metal(new Color(0.88f, 0.89f, 0.90f), 0.55f, 0.0f));
            Part(root, PrimitiveType.Cube, "Frame", new Vector3(0f, 1.55f, 0.03f), new Vector3(1.98f, 1.18f, 0.03f), Frame);
            Part(root, PrimitiveType.Cube, "Tray", new Vector3(0f, 0.98f, -0.05f), new Vector3(1.6f, 0.04f, 0.10f), Frame);
        }
    }
}
