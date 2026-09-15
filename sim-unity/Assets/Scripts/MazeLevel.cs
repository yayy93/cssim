using System.Collections.Generic;
using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>One firewall barrier standing in a corridor, cleared by a correct answer.</summary>
    public class Barrier
    {
        public GameObject Root;
        public Vector3 Position;
        public bool Cleared;

        public void Clear()
        {
            Cleared = true;
            if (Root != null)
            {
                Object.Destroy(Root);
                Root = null;
            }
        }
    }

    /// <summary>
    /// Builds one maze floor: walls, lighting, the barriers on the mandatory route, the
    /// access key, and the firewall that key opens.
    /// </summary>
    public class MazeLevel
    {
        public Transform Root { get; private set; }

        public MazeGrid Grid { get; private set; }

        public List<Barrier> Barriers { get; } = new List<Barrier>();

        public Vector3 StartPosition { get; private set; }

        /// <summary>Yaw that faces an open side of the start cell, so spawn never stares at a wall.</summary>
        public float StartFacing { get; private set; }

        public Vector3 KeyPosition { get; private set; }

        public Vector3 FirewallPosition { get; private set; }

        public GameObject KeyObject { get; private set; }

        public GameObject FirewallObject { get; private set; }

        private readonly int level;

        public MazeLevel(int level)
        {
            this.level = level;
        }

        public void Build()
        {
            int size = GameConfig.MazeSize(level);
            // Seeded by level, so retrying a floor gives back the same maze.
            Grid = new MazeGrid(size, 9170 + level * 37);
            Root = new GameObject("MazeLevel" + level).transform;

            Vector2Int start = Vector2Int.zero;
            // The firewall goes in the deepest cell. The key goes somewhere off that direct
            // route, so reaching the exit always means a detour rather than a straight run.
            Vector2Int exit = Grid.FurthestFrom(start);
            Vector2Int key = ChooseKeyCell(start, exit);

            StartFacing = OpenFacing(start);
            if (ApiClient.QueryParam("debug") == "1")
            {
                Debug.Log($"[cssim] level {level} size {size} start {start} key {key} exit {exit}");
                Debug.Log($"[cssim] facing {StartFacing} route {DescribeRoute(Grid.PathBetween(start, key))}");
                Debug.Log($"[cssim] route2 {DescribeRoute(Grid.PathBetween(key, exit))}");
                Debug.Log($"[cssim] cells key {key.x},{key.y} exit {exit.x},{exit.y}");
                Debug.Log($"[cssim] maze {size} {DescribeWalls()}");
            }

            StartPosition = Grid.CellToWorld(start) + Vector3.up * 0.1f;
            KeyPosition = Grid.CellToWorld(key);
            FirewallPosition = Grid.CellToWorld(exit);

            BuildShell(size);
            BuildWalls();
            BuildBarriers(start, key, exit);
            BuildKey();
            BuildFirewall();
            BuildLighting();
        }

        public void Destroy()
        {
            if (Root != null)
            {
                Object.Destroy(Root.gameObject);
                Root = null;
            }
            Barriers.Clear();
        }

        /// <summary>
        /// The wall layout as one hex digit per cell, bits N=1 E=2 S=4 W=8, row-major by z.
        /// Lets an external driver reason about the maze without guessing.
        /// </summary>
        private string DescribeWalls()
        {
            System.Text.StringBuilder builder = new System.Text.StringBuilder();
            for (int z = 0; z < Grid.Size; z++)
            {
                for (int x = 0; x < Grid.Size; x++)
                {
                    int bits = (Grid.HasWall(x, z, 0) ? 1 : 0)
                        | (Grid.HasWall(x, z, 1) ? 2 : 0)
                        | (Grid.HasWall(x, z, 2) ? 4 : 0)
                        | (Grid.HasWall(x, z, 3) ? 8 : 0);
                    builder.Append(bits.ToString("x"));
                }
            }
            return builder.ToString();
        }

        /// <summary>Compass letters for a route, used by the debug overlay and by tests.</summary>
        private static string DescribeRoute(List<Vector2Int> path)
        {
            System.Text.StringBuilder builder = new System.Text.StringBuilder();
            for (int i = 1; i < path.Count; i++)
            {
                Vector2Int step = path[i] - path[i - 1];
                builder.Append(step.y > 0 ? 'N' : step.y < 0 ? 'S' : step.x > 0 ? 'E' : 'W');
            }
            return builder.ToString();
        }

        /// <summary>Compass yaw of the first open side of a cell: N, E, S then W.</summary>
        private float OpenFacing(Vector2Int cell)
        {
            float[] yaw = { 0f, 90f, 180f, 270f };
            for (int d = 0; d < 4; d++)
            {
                if (!Grid.HasWall(cell.x, cell.y, d))
                {
                    return yaw[d];
                }
            }
            return 0f;
        }

        /// <summary>
        /// Picks the cell furthest from the start that does not sit on the start-to-exit
        /// path, so the key is a genuine detour. Falls back to the middle of that path on
        /// the degenerate mazes where every cell lies on it.
        /// </summary>
        private Vector2Int ChooseKeyCell(Vector2Int start, Vector2Int exit)
        {
            List<Vector2Int> mainRoute = Grid.PathBetween(start, exit);
            HashSet<Vector2Int> onRoute = new HashSet<Vector2Int>(mainRoute);
            int[,] fromStart = Grid.DistancesFrom(start);

            Vector2Int best = start;
            int bestDistance = -1;
            for (int x = 0; x < Grid.Size; x++)
            {
                for (int z = 0; z < Grid.Size; z++)
                {
                    Vector2Int cell = new Vector2Int(x, z);
                    if (onRoute.Contains(cell) || fromStart[x, z] <= bestDistance)
                    {
                        continue;
                    }
                    best = cell;
                    bestDistance = fromStart[x, z];
                }
            }

            if (bestDistance < 0)
            {
                return mainRoute[Mathf.Max(1, mainRoute.Count / 2)];
            }
            return best;
        }

        // ------------------------------------------------------------------ geometry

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

        private void BuildShell(int size)
        {
            float span = size * GameConfig.CellSize;
            Box("Floor", new Vector3(0f, -0.1f, 0f), new Vector3(span, 0.2f, span), GameMaterials.Floor, true);
            Box("Ceiling", new Vector3(0f, GameConfig.WallHeight, 0f),
                new Vector3(span, 0.2f, span), GameMaterials.Ceiling, false);
        }

        private void BuildWalls()
        {
            int size = Grid.Size;
            float half = GameConfig.CellSize * 0.5f;
            float thickness = 0.35f;

            for (int x = 0; x < size; x++)
            {
                for (int z = 0; z < size; z++)
                {
                    Vector3 centre = Grid.CellToWorld(new Vector2Int(x, z));

                    // Only north and east are drawn per cell; the outer south and west edges
                    // are added explicitly. That way no wall is built twice.
                    if (Grid.HasWall(x, z, 0))
                    {
                        WallSegment(centre + new Vector3(0f, 0f, half),
                            new Vector3(GameConfig.CellSize + thickness, GameConfig.WallHeight, thickness));
                    }
                    if (Grid.HasWall(x, z, 1))
                    {
                        WallSegment(centre + new Vector3(half, 0f, 0f),
                            new Vector3(thickness, GameConfig.WallHeight, GameConfig.CellSize + thickness));
                    }
                    if (z == 0 && Grid.HasWall(x, z, 2))
                    {
                        WallSegment(centre + new Vector3(0f, 0f, -half),
                            new Vector3(GameConfig.CellSize + thickness, GameConfig.WallHeight, thickness));
                    }
                    if (x == 0 && Grid.HasWall(x, z, 3))
                    {
                        WallSegment(centre + new Vector3(-half, 0f, 0f),
                            new Vector3(thickness, GameConfig.WallHeight, GameConfig.CellSize + thickness));
                    }
                }
            }
        }

        private void WallSegment(Vector3 position, Vector3 scale)
        {
            Box("Wall", position + Vector3.up * (GameConfig.WallHeight * 0.5f), scale, GameMaterials.Wall, true);
        }

        // ------------------------------------------------------------------ contents

        /// <summary>
        /// Barriers are placed on the route to the key and on the route from the key to the
        /// firewall. Because the maze is perfect, those routes are the only ones, so every
        /// barrier is a question the player has to answer rather than walk around.
        /// </summary>
        private void BuildBarriers(Vector2Int start, Vector2Int key, Vector2Int exit)
        {
            List<Vector2Int> toKey = Grid.PathBetween(start, key);
            List<Vector2Int> toExit = Grid.PathBetween(key, exit);

            int wanted = GameConfig.BarrierCount(level);
            int firstLeg = Mathf.CeilToInt(wanted / 2f);

            PlaceAlong(toKey, firstLeg);
            PlaceAlong(toExit, wanted - firstLeg);
        }

        private void PlaceAlong(List<Vector2Int> path, int count)
        {
            if (path.Count < 2 || count <= 0)
            {
                return;
            }

            // Spread them along the leg, skipping the very first step so the player is never
            // blocked before they have moved.
            int steps = path.Count - 1;
            for (int i = 1; i <= count; i++)
            {
                int index = Mathf.Clamp(Mathf.RoundToInt(i * steps / (float)(count + 1)), 1, steps);
                Vector2Int from = path[index - 1];
                Vector2Int to = path[index];
                AddBarrier(from, to);
            }
        }

        private void AddBarrier(Vector2Int from, Vector2Int to)
        {
            Vector3 a = Grid.CellToWorld(from);
            Vector3 b = Grid.CellToWorld(to);
            Vector3 middle = (a + b) * 0.5f;

            foreach (Barrier existing in Barriers)
            {
                if ((existing.Position - middle).sqrMagnitude < 0.01f)
                {
                    return;
                }
            }

            bool alongZ = Mathf.Abs(b.z - a.z) > Mathf.Abs(b.x - a.x);
            Vector3 scale = alongZ
                ? new Vector3(GameConfig.CellSize - 0.3f, GameConfig.WallHeight - 0.4f, 0.18f)
                : new Vector3(0.18f, GameConfig.WallHeight - 0.4f, GameConfig.CellSize - 0.3f);

            GameObject slab = Box("Barrier", middle + Vector3.up * (GameConfig.WallHeight - 0.4f) * 0.5f,
                scale, GameMaterials.Translucent(new Color(1f, 0.42f, 0.32f, 0.45f),
                    new Color(0.85f, 0.22f, 0.16f)), true);

            GameObject glow = new GameObject("BarrierGlow");
            glow.transform.SetParent(slab.transform, false);
            Light light = glow.AddComponent<Light>();
            light.type = LightType.Point;
            light.color = new Color(1f, 0.45f, 0.35f);
            light.range = 5.5f;
            light.intensity = 1.6f;

            Barriers.Add(new Barrier { Root = slab, Position = middle });
        }

        private void BuildKey()
        {
            KeyObject = Box("AccessKey", KeyPosition + Vector3.up * 1.1f,
                new Vector3(0.45f, 0.45f, 0.45f), GameMaterials.Glow(UiKit.Warn), false);
            KeyObject.transform.localRotation = Quaternion.Euler(35f, 20f, 15f);

            GameObject glow = new GameObject("KeyGlow");
            glow.transform.SetParent(KeyObject.transform, false);
            Light light = glow.AddComponent<Light>();
            light.type = LightType.Point;
            light.color = UiKit.Warn;
            light.range = 8f;
            light.intensity = 2.2f;

            KeyObject.AddComponent<Spinner>();
        }

        private void BuildFirewall()
        {
            FirewallObject = Box("Firewall", FirewallPosition + Vector3.up * 1.4f,
                new Vector3(GameConfig.CellSize - 0.6f, 2.8f, GameConfig.CellSize - 0.6f),
                GameMaterials.Translucent(new Color(0.42f, 0.62f, 1f, 0.4f), new Color(0.2f, 0.4f, 1f)), false);

            GameObject glow = new GameObject("FirewallGlow");
            glow.transform.SetParent(FirewallObject.transform, false);
            Light light = glow.AddComponent<Light>();
            light.type = LightType.Point;
            light.color = UiKit.Indigo;
            light.range = 10f;
            light.intensity = 2.4f;
        }

        private void BuildLighting()
        {
            RenderSettings.ambientMode = UnityEngine.Rendering.AmbientMode.Flat;
            RenderSettings.ambientLight = new Color(0.05f, 0.055f, 0.09f);
            RenderSettings.fog = true;
            RenderSettings.fogMode = FogMode.Exponential;
            RenderSettings.fogColor = new Color(0.02f, 0.025f, 0.05f);
            RenderSettings.fogDensity = 0.035f;
        }
    }

    /// <summary>Slow rotation, so pickups read as interactive.</summary>
    public class Spinner : MonoBehaviour
    {
        private void Update()
        {
            transform.Rotate(12f * Time.deltaTime, 45f * Time.deltaTime, 8f * Time.deltaTime);
        }
    }
}
