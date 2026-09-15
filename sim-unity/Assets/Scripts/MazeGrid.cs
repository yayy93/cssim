using System;
using System.Collections.Generic;
using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>
    /// A perfect maze on a square grid, carved with a depth-first backtracker. "Perfect"
    /// means exactly one route between any two cells, which is what lets the level place
    /// barriers that the player cannot walk around.
    /// </summary>
    public sealed class MazeGrid
    {
        /// <summary>Direction order: 0 north (+z), 1 east (+x), 2 south (-z), 3 west (-x).</summary>
        public static readonly int[] Dx = { 0, 1, 0, -1 };

        public static readonly int[] Dz = { 1, 0, -1, 0 };

        public int Size { get; }

        // walls[x, z, direction] - true while that side of the cell is still solid.
        private readonly bool[,,] walls;

        public MazeGrid(int size, int seed)
        {
            Size = size;
            walls = new bool[size, size, 4];
            for (int x = 0; x < size; x++)
            {
                for (int z = 0; z < size; z++)
                {
                    for (int d = 0; d < 4; d++)
                    {
                        walls[x, z, d] = true;
                    }
                }
            }
            Carve(new System.Random(seed));
        }

        public bool HasWall(int x, int z, int direction)
        {
            return walls[x, z, direction];
        }

        public bool InBounds(int x, int z)
        {
            return x >= 0 && z >= 0 && x < Size && z < Size;
        }

        public static int Opposite(int direction)
        {
            return (direction + 2) % 4;
        }

        private void Carve(System.Random random)
        {
            bool[,] visited = new bool[Size, Size];
            Stack<Vector2Int> stack = new Stack<Vector2Int>();
            Vector2Int current = Vector2Int.zero;
            visited[0, 0] = true;
            stack.Push(current);

            int[] order = { 0, 1, 2, 3 };

            while (stack.Count > 0)
            {
                current = stack.Peek();
                Shuffle(order, random);

                bool advanced = false;
                foreach (int d in order)
                {
                    int nx = current.x + Dx[d];
                    int nz = current.y + Dz[d];
                    if (!InBounds(nx, nz) || visited[nx, nz])
                    {
                        continue;
                    }

                    walls[current.x, current.y, d] = false;
                    walls[nx, nz, Opposite(d)] = false;
                    visited[nx, nz] = true;
                    stack.Push(new Vector2Int(nx, nz));
                    advanced = true;
                    break;
                }

                if (!advanced)
                {
                    stack.Pop();
                }
            }
        }

        private static void Shuffle(int[] values, System.Random random)
        {
            for (int i = values.Length - 1; i > 0; i--)
            {
                int j = random.Next(i + 1);
                (values[i], values[j]) = (values[j], values[i]);
            }
        }

        /// <summary>
        /// The route between two cells. In a perfect maze this is the only route, so every
        /// cell on it is somewhere the player must pass through.
        /// </summary>
        public List<Vector2Int> PathBetween(Vector2Int from, Vector2Int to)
        {
            Vector2Int[,] cameFrom = new Vector2Int[Size, Size];
            bool[,] seen = new bool[Size, Size];
            Queue<Vector2Int> queue = new Queue<Vector2Int>();

            seen[from.x, from.y] = true;
            queue.Enqueue(from);

            while (queue.Count > 0)
            {
                Vector2Int cell = queue.Dequeue();
                if (cell == to)
                {
                    break;
                }

                for (int d = 0; d < 4; d++)
                {
                    if (walls[cell.x, cell.y, d])
                    {
                        continue;
                    }
                    int nx = cell.x + Dx[d];
                    int nz = cell.y + Dz[d];
                    if (!InBounds(nx, nz) || seen[nx, nz])
                    {
                        continue;
                    }
                    seen[nx, nz] = true;
                    cameFrom[nx, nz] = cell;
                    queue.Enqueue(new Vector2Int(nx, nz));
                }
            }

            List<Vector2Int> path = new List<Vector2Int>();
            if (!seen[to.x, to.y])
            {
                return path;
            }

            Vector2Int step = to;
            while (step != from)
            {
                path.Add(step);
                step = cameFrom[step.x, step.y];
            }
            path.Add(from);
            path.Reverse();
            return path;
        }

        /// <summary>Step counts from a cell to every other cell, or -1 where unreachable.</summary>
        public int[,] DistancesFrom(Vector2Int origin)
        {
            int[,] distance = new int[Size, Size];
            for (int x = 0; x < Size; x++)
            {
                for (int z = 0; z < Size; z++)
                {
                    distance[x, z] = -1;
                }
            }

            bool[,] seen = new bool[Size, Size];
            Queue<Vector2Int> queue = new Queue<Vector2Int>();
            seen[origin.x, origin.y] = true;
            distance[origin.x, origin.y] = 0;
            queue.Enqueue(origin);

            while (queue.Count > 0)
            {
                Vector2Int cell = queue.Dequeue();
                for (int d = 0; d < 4; d++)
                {
                    if (walls[cell.x, cell.y, d])
                    {
                        continue;
                    }
                    int nx = cell.x + Dx[d];
                    int nz = cell.y + Dz[d];
                    if (!InBounds(nx, nz) || seen[nx, nz])
                    {
                        continue;
                    }
                    seen[nx, nz] = true;
                    distance[nx, nz] = distance[cell.x, cell.y] + 1;
                    queue.Enqueue(new Vector2Int(nx, nz));
                }
            }
            return distance;
        }

        /// <summary>The cell furthest from <paramref name="origin"/>, measured through the maze.</summary>
        public Vector2Int FurthestFrom(Vector2Int origin)
        {
            int[,] distance = new int[Size, Size];
            bool[,] seen = new bool[Size, Size];
            Queue<Vector2Int> queue = new Queue<Vector2Int>();
            seen[origin.x, origin.y] = true;
            queue.Enqueue(origin);

            Vector2Int best = origin;
            int bestDistance = -1;

            while (queue.Count > 0)
            {
                Vector2Int cell = queue.Dequeue();
                if (distance[cell.x, cell.y] > bestDistance)
                {
                    bestDistance = distance[cell.x, cell.y];
                    best = cell;
                }

                for (int d = 0; d < 4; d++)
                {
                    if (walls[cell.x, cell.y, d])
                    {
                        continue;
                    }
                    int nx = cell.x + Dx[d];
                    int nz = cell.y + Dz[d];
                    if (!InBounds(nx, nz) || seen[nx, nz])
                    {
                        continue;
                    }
                    seen[nx, nz] = true;
                    distance[nx, nz] = distance[cell.x, cell.y] + 1;
                    queue.Enqueue(new Vector2Int(nx, nz));
                }
            }

            return best;
        }

        /// <summary>The cell containing a world position; the inverse of CellToWorld.</summary>
        public Vector2Int WorldToCell(Vector3 position)
        {
            float offset = (Size - 1) * GameConfig.CellSize * 0.5f;
            return new Vector2Int(
                Mathf.RoundToInt((position.x + offset) / GameConfig.CellSize),
                Mathf.RoundToInt((position.z + offset) / GameConfig.CellSize));
        }

        /// <summary>World position of a cell centre, with the grid centred on the origin.</summary>
        public Vector3 CellToWorld(Vector2Int cell)
        {
            float offset = (Size - 1) * GameConfig.CellSize * 0.5f;
            return new Vector3(cell.x * GameConfig.CellSize - offset, 0f,
                cell.y * GameConfig.CellSize - offset);
        }
    }
}
