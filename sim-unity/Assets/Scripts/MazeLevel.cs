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

        /// <summary>
        /// Holds the shell, the walls and all the dressing: anything that is built once and
        /// then never moves. Combined into a single mesh after the build, which is what
        /// makes the prop count affordable in a browser.
        /// </summary>
        private Transform staticRoot;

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
            staticRoot = new GameObject("Static").transform;
            staticRoot.SetParent(Root, false);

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
            BuildDressing();

            // One mesh for the whole fixed floor. Lights, pickups, barriers and the dust stay
            // outside it, because batching freezes a renderer's transform.
            StaticBatchingUtility.Combine(staticRoot.gameObject);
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

        private GameObject Box(string name, Vector3 position, Vector3 scale, Material material, bool collide,
            Transform parent = null)
        {
            GameObject box = GameObject.CreatePrimitive(PrimitiveType.Cube);
            box.name = name;
            box.transform.SetParent(parent ?? Root, false);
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
            Box("Floor", new Vector3(0f, -0.1f, 0f), new Vector3(span, 0.2f, span),
                GameMaterials.FloorFor(span), true, staticRoot);
            Box("Ceiling", new Vector3(0f, GameConfig.WallHeight, 0f),
                new Vector3(span, 0.2f, span), GameMaterials.CeilingFor(span), false, staticRoot);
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
            Box("Wall", position + Vector3.up * (GameConfig.WallHeight * 0.5f), scale, GameMaterials.Wall, true, staticRoot);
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

        // ------------------------------------------------------------------ dressing

        /// <summary>A capsule-free cylinder, for pipework and conduit.</summary>
        private GameObject Cylinder(string name, Vector3 position, Quaternion rotation, Vector3 scale, Material material)
        {
            GameObject tube = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
            tube.name = name;
            tube.transform.SetParent(staticRoot, false);
            tube.transform.localPosition = position;
            tube.transform.localRotation = rotation;
            tube.transform.localScale = scale;
            tube.GetComponent<MeshRenderer>().sharedMaterial = material;
            Object.Destroy(tube.GetComponent<CapsuleCollider>());
            return tube;
        }

        /// <summary>Walls standing around a cell. Three of them means a dead end.</summary>
        private int WallCount(int x, int z)
        {
            int count = 0;
            for (int d = 0; d < 4; d++)
            {
                if (Grid.HasWall(x, z, d))
                {
                    count++;
                }
            }
            return count;
        }

        /// <summary>
        /// Everything in the maze that is not structure: light fixtures, conduit along the
        /// ceiling, racks filling the dead ends, and dust in the air. None of it is
        /// collidable except the racks, so none of it changes how the maze is solved.
        /// </summary>
        private void BuildDressing()
        {
            // One instance of each, shared by every prop, so the dressing costs a handful of
            // materials rather than one per object.
            Material housing = GameMaterials.Metal(new Color(0.58f, 0.60f, 0.64f), 0.4f, 0.25f);
            Material conduit = GameMaterials.Metal(new Color(0.42f, 0.44f, 0.48f), 0.35f, 0.4f);
            Material rackBody = GameMaterials.Metal(new Color(0.17f, 0.18f, 0.22f), 0.35f, 0.45f);
            Material tubeGlow = GameMaterials.Emissive(new Color(0.95f, 0.96f, 1f), new Color(0.95f, 0.97f, 1f) * 2.2f);

            System.Random random = new System.Random(4409 + level * 131);
            int fixtures = 0;
            int props = 0;
            int racks = 0;

            for (int x = 0; x < Grid.Size; x++)
            {
                for (int z = 0; z < Grid.Size; z++)
                {
                    Vector3 centre = Grid.CellToWorld(new Vector2Int(x, z));
                    int walls = WallCount(x, z);

                    // A strip light under the ceiling, on roughly every third cell. Only some
                    // of them carry a real light; the rest are emissive housings, which keeps
                    // the per-pixel light budget for the ones the player is standing under.
                    if ((x * 7 + z * 13) % 2 == 0 && walls < 4)
                    {
                        BuildStripLight(centre, housing, tubeGlow, true);
                        fixtures++;
                    }

                    // Conduit runs the length of any corridor open to the north.
                    if (!Grid.HasWall(x, z, 0) && (x + z) % 2 == 0)
                    {
                        BuildConduit(centre, conduit, true);
                    }
                    if (!Grid.HasWall(x, z, 1) && (x + z) % 3 == 0)
                    {
                        BuildConduit(centre, conduit, false);
                    }

                    // Dead ends become alcoves with a rack in them, which is what turns a
                    // wrong turn from an empty box into somewhere you have been.
                    bool occupied = (centre - KeyPosition).sqrMagnitude < 1f
                        || (centre - FirewallPosition).sqrMagnitude < 1f
                        || (centre - StartPosition).sqrMagnitude < 1f;
                    if (walls == 3 && !occupied && random.NextDouble() < 0.75)
                    {
                        BuildRack(centre, OpenFacing(new Vector2Int(x, z)), rackBody, random);
                        racks++;
                    }
                    else if (!occupied && walls > 0 && random.NextDouble() < 0.52)
                    {
                        PlaceOfficeProp(new Vector2Int(x, z), centre, random);
                        props++;
                    }
                }
            }

            BuildDust();
            BuildReflection();

            if (ApiClient.QueryParam("debug") == "1")
            {
                Debug.Log($"[cssim] level {level} dressing: {fixtures} fixtures, {props} props, {racks} racks");
            }
        }

        /// <summary>
        /// Stands one piece of furniture against a wall of the cell. The prop faces into the
        /// room, inset far enough that the walkable middle of the cell stays clear.
        /// </summary>
        private void PlaceOfficeProp(Vector2Int cell, Vector3 centre, System.Random random)
        {
            List<int> closed = new List<int>();
            for (int d = 0; d < 4; d++)
            {
                if (Grid.HasWall(cell.x, cell.y, d))
                {
                    closed.Add(d);
                }
            }
            if (closed.Count == 0)
            {
                return;
            }

            int side = closed[random.Next(closed.Count)];
            Vector3[] towardWall = { Vector3.forward, Vector3.right, Vector3.back, Vector3.left };
            // Face away from the wall the prop is standing against.
            float[] facingYaw = { 180f, 270f, 0f, 90f };

            OfficeProps.Kind kind = PickProp(random);
            // A whiteboard hangs flat on the wall; everything else needs floor clearance.
            float inset = kind == OfficeProps.Kind.Whiteboard
                ? GameConfig.CellSize * 0.5f - 0.2f
                : GameConfig.CellSize * 0.5f - 0.75f;

            OfficeProps.Build(kind, staticRoot, centre + towardWall[side] * inset, facingYaw[side], random);
        }

        /// <summary>
        /// Weighted so desks and partitions dominate. A floor of nothing but water coolers
        /// is as unconvincing as a floor of nothing at all.
        /// </summary>
        private static OfficeProps.Kind PickProp(System.Random random)
        {
            double roll = random.NextDouble();
            if (roll < 0.38) return OfficeProps.Kind.Desk;
            if (roll < 0.62) return OfficeProps.Kind.Partition;
            if (roll < 0.78) return OfficeProps.Kind.Cabinet;
            if (roll < 0.90) return OfficeProps.Kind.Plant;
            if (roll < 0.96) return OfficeProps.Kind.Whiteboard;
            return OfficeProps.Kind.Cooler;
        }

        /// <summary>A recessed ceiling fixture: a dark housing with a lit tube inside it.</summary>
        private void BuildStripLight(Vector3 centre, Material housing, Material tube, bool lit)
        {
            float y = GameConfig.WallHeight - 0.18f;
            Box("Fixture", centre + new Vector3(0f, y, 0f),
                new Vector3(1.9f, 0.14f, 0.5f), housing, false, staticRoot);
            Box("FixtureTube", centre + new Vector3(0f, y - 0.09f, 0f),
                new Vector3(1.55f, 0.05f, 0.26f), tube, false, staticRoot);

            if (!lit)
            {
                return;
            }

            GameObject lamp = new GameObject("FixtureLight");
            lamp.transform.SetParent(Root, false);
            lamp.transform.localPosition = centre + new Vector3(0f, y - 0.3f, 0f);
            Light light = lamp.AddComponent<Light>();
            light.type = LightType.Point;
            light.color = new Color(0.94f, 0.96f, 1f);
            light.range = GameConfig.CellSize * 2.4f;
            light.intensity = 0.8f;
            light.shadows = LightShadows.Hard;
        }

        /// <summary>Two parallel pipes crossing a cell under the ceiling.</summary>
        private void BuildConduit(Vector3 centre, Material material, bool alongZ)
        {
            float y = GameConfig.WallHeight - 0.34f;
            float length = GameConfig.CellSize * 0.5f;
            Quaternion rotation = alongZ ? Quaternion.Euler(90f, 0f, 0f) : Quaternion.Euler(0f, 0f, 90f);

            for (int i = 0; i < 2; i++)
            {
                float offset = i == 0 ? -0.22f : 0.22f;
                Vector3 across = alongZ ? new Vector3(offset, 0f, 0f) : new Vector3(0f, 0f, offset);
                Cylinder("Conduit", centre + across + new Vector3(0f, y, 0f),
                    rotation, new Vector3(0.09f, length, 0.09f), material);
            }
        }

        /// <summary>
        /// A server rack against the closed side of a dead end, with a column of indicator
        /// lights that blink out of step with each other.
        /// </summary>
        private void BuildRack(Vector3 centre, float openYaw, Material body, System.Random random)
        {
            // Stand the rack against the wall opposite the opening.
            Quaternion facing = Quaternion.Euler(0f, openYaw, 0f);
            Vector3 back = facing * Vector3.back * (GameConfig.CellSize * 0.5f - 0.42f);

            GameObject rack = Box("Rack", centre + back + new Vector3(0f, 1.05f, 0f),
                new Vector3(1.5f, 2.1f, 0.72f), body, true, staticRoot);
            rack.transform.localRotation = facing;

            Color[] palette = { UiKit.Ok, UiKit.Indigo, UiKit.Warn };
            int rows = 4 + random.Next(3);
            for (int i = 0; i < rows; i++)
            {
                Color colour = palette[random.Next(palette.Length)];
                GameObject led = GameObject.CreatePrimitive(PrimitiveType.Cube);
                led.name = "RackLed";
                led.transform.SetParent(rack.transform, false);
                // Local space of a 1.5 x 2.1 x 0.72 box, so these are fractions of the rack.
                led.transform.localPosition = new Vector3(-0.28f + (i % 2) * 0.1f,
                    0.36f - i * (0.72f / rows), 0.52f);
                led.transform.localScale = new Vector3(0.30f, 0.030f, 0.04f);
                led.GetComponent<MeshRenderer>().sharedMaterial = GameMaterials.Glow(colour);
                Object.Destroy(led.GetComponent<BoxCollider>());
                led.AddComponent<Blinker>().Configure(0.6f + (float)random.NextDouble() * 2.4f);
            }
        }

        /// <summary>Slow motes drifting through the whole floor, lit by whatever passes them.</summary>
        private void BuildDust()
        {
            float span = Grid.Size * GameConfig.CellSize;

            GameObject dustObject = new GameObject("Dust");
            dustObject.transform.SetParent(Root, false);
            ParticleSystem system = dustObject.AddComponent<ParticleSystem>();

            ParticleSystem.MainModule main = system.main;
            main.loop = true;
            main.startLifetime = 14f;
            main.startSpeed = 0.07f;
            main.startSize = 0.022f;
            main.startColor = new Color(0.72f, 0.80f, 1f, 0.35f);
            main.maxParticles = 260;
            main.simulationSpace = ParticleSystemSimulationSpace.Local;
            main.gravityModifier = -0.004f;

            ParticleSystem.EmissionModule emission = system.emission;
            emission.rateOverTime = 18f;

            ParticleSystem.ShapeModule shape = system.shape;
            shape.shapeType = ParticleSystemShapeType.Box;
            shape.scale = new Vector3(span, GameConfig.WallHeight, span);
            dustObject.transform.localPosition = new Vector3(0f, GameConfig.WallHeight * 0.5f, 0f);

            ParticleSystemRenderer renderer = dustObject.GetComponent<ParticleSystemRenderer>();
            renderer.sharedMaterial = GameMaterials.Particle(new Color(0.72f, 0.80f, 1f, 0.35f));
            renderer.renderMode = ParticleSystemRenderMode.Billboard;
        }

        /// <summary>
        /// One probe rendered a single time at the centre of the floor. Without it the
        /// metal in the walls has nothing to reflect and reads as flat paint.
        /// </summary>
        private void BuildReflection()
        {
            GameObject probeObject = new GameObject("MazeReflection");
            probeObject.transform.SetParent(Root, false);
            probeObject.transform.localPosition = new Vector3(0f, GameConfig.WallHeight * 0.5f, 0f);

            ReflectionProbe probe = probeObject.AddComponent<ReflectionProbe>();
            probe.mode = UnityEngine.Rendering.ReflectionProbeMode.Realtime;
            probe.refreshMode = UnityEngine.Rendering.ReflectionProbeRefreshMode.ViaScripting;
            probe.timeSlicingMode = UnityEngine.Rendering.ReflectionProbeTimeSlicingMode.AllFacesAtOnce;
            probe.size = new Vector3(Grid.Size * GameConfig.CellSize, GameConfig.WallHeight * 2f,
                Grid.Size * GameConfig.CellSize);
            probe.resolution = 64;
            probe.cullingMask = ~0;
            probe.RenderProbe();
        }

        private void BuildLighting()
        {
            RenderSettings.ambientMode = UnityEngine.Rendering.AmbientMode.Flat;
            // A lit office, not a cave: ambient carries the room and the fixtures pick out
            // the near corridor, rather than the torch being the only source of light.
            // Gamma colour space: what reaches the screen is roughly ambient x albedo, so
            // this value is the ceiling on how bright the floor can ever be. At 0.34 the
            // whole level was clamped to a third of its intended brightness.
            RenderSettings.ambientLight = new Color(0.78f, 0.80f, 0.84f);
            RenderSettings.fog = true;
            RenderSettings.fogMode = FogMode.Exponential;
            // Fog now only softens the far end of a corridor; it no longer hides the walls.
            RenderSettings.fogColor = new Color(0.54f, 0.57f, 0.62f);
            RenderSettings.fogDensity = 0.011f;
        }
    }

    /// <summary>An indicator that cycles on and off on its own period.</summary>
    public class Blinker : MonoBehaviour
    {
        private Renderer target;
        private float period = 1.4f;
        private float phase;

        public void Configure(float seconds)
        {
            period = Mathf.Max(0.2f, seconds);
            phase = Random.value * period;
        }

        private void Start()
        {
            target = GetComponent<Renderer>();
        }

        private void Update()
        {
            if (target == null)
            {
                return;
            }
            // Mostly on, with a short dark beat, which reads as activity rather than a strobe.
            float t = Mathf.Repeat(Time.time + phase, period) / period;
            target.enabled = t > 0.18f;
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
