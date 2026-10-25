using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>
    /// Surface detail generated at build-free runtime. The project ships no art, so every
    /// texture here is drawn from noise and a few rules the first time it is asked for.
    ///
    /// The point is the normal maps rather than the colour. Flat-shaded cubes read as
    /// geometry; the same cubes with a bumped surface catch the torch as the player turns,
    /// which is most of what makes a corridor feel like a place.
    /// </summary>
    public static class ProcTexture
    {
        /// <summary>Texture edge in pixels. 256 keeps the whole set well inside WebGL's memory budget.</summary>
        private const int Size = 256;

        private static Texture2D wallAlbedo;
        private static Texture2D wallNormal;
        private static Texture2D floorAlbedo;
        private static Texture2D floorNormal;
        private static Texture2D ceilingAlbedo;
        private static Texture2D ceilingNormal;

        public static Texture2D WallAlbedo => wallAlbedo ??= BuildAlbedo(WallHeightAt, 0.30f);

        public static Texture2D WallNormal => wallNormal ??= BuildNormal(WallHeightAt, 2.6f);

        public static Texture2D FloorAlbedo => floorAlbedo ??= BuildAlbedo(FloorHeightAt, 0.26f);

        public static Texture2D FloorNormal => floorNormal ??= BuildNormal(FloorHeightAt, 1.9f);

        public static Texture2D CeilingAlbedo => ceilingAlbedo ??= BuildAlbedo(CeilingHeightAt, 0.22f);

        public static Texture2D CeilingNormal => ceilingNormal ??= BuildNormal(CeilingHeightAt, 2.0f);

        // ------------------------------------------------------------------ height fields

        /// <summary>
        /// Wall plating: tall panels divided by recessed seams, with a rivet at each corner
        /// and enough fine noise that the flat areas are never perfectly flat.
        /// </summary>
        private static float WallHeightAt(float u, float v)
        {
            float height = 0.62f;

            // Two vertical seams and three horizontal ones, cut into the surface.
            height -= Seam(u, 3f, 0.022f) * 0.5f;
            height -= Seam(v, 2f, 0.03f) * 0.5f;

            // Rivets just inside each panel corner.
            float px = Mathf.Repeat(u * 3f, 1f);
            float pv = Mathf.Repeat(v * 2f, 1f);
            height += Rivet(px, pv, 0.10f, 0.10f) + Rivet(px, pv, 0.90f, 0.10f)
                + Rivet(px, pv, 0.10f, 0.90f) + Rivet(px, pv, 0.90f, 0.90f);

            // Brushed grain, stretched vertically so it reads as a milled finish.
            height += (Mathf.PerlinNoise(u * 220f, v * 26f) - 0.5f) * 0.05f;
            height += (Mathf.PerlinNoise(u * 14f, v * 14f) - 0.5f) * 0.09f;
            return height;
        }

        /// <summary>Floor plates on a tighter grid, scuffed, with a shallow dip at each plate centre.</summary>
        private static float FloorHeightAt(float u, float v)
        {
            float height = 0.6f;
            height -= Seam(u, 4f, 0.03f) * 0.75f;
            height -= Seam(v, 4f, 0.03f) * 0.75f;

            float px = Mathf.Repeat(u * 4f, 1f);
            float pv = Mathf.Repeat(v * 4f, 1f);
            float toCentre = Vector2.Distance(new Vector2(px, pv), new Vector2(0.5f, 0.5f));
            height -= Mathf.SmoothStep(0f, 1f, Mathf.Clamp01(0.42f - toCentre) * 2.4f) * 0.04f;

            height += (Mathf.PerlinNoise(u * 90f, v * 90f) - 0.5f) * 0.10f;
            height += (Mathf.PerlinNoise(u * 9f, v * 9f) - 0.5f) * 0.07f;
            return height;
        }

        /// <summary>Ceiling tiles, perforated like an acoustic panel.</summary>
        private static float CeilingHeightAt(float u, float v)
        {
            float height = 0.6f;
            height -= Seam(u, 2f, 0.035f) * 0.6f;
            height -= Seam(v, 2f, 0.035f) * 0.6f;

            // A dot grid of perforations across each tile.
            float px = Mathf.Repeat(u * 16f, 1f);
            float pv = Mathf.Repeat(v * 16f, 1f);
            height -= Rivet(px, pv, 0.5f, 0.5f) * 1.4f;

            height += (Mathf.PerlinNoise(u * 40f, v * 40f) - 0.5f) * 0.05f;
            return height;
        }

        // ------------------------------------------------------------------ helpers

        /// <summary>A recessed line every <paramref name="repeats"/> across the axis, 1 at the seam.</summary>
        private static float Seam(float t, float repeats, float width)
        {
            float local = Mathf.Repeat(t * repeats, 1f);
            float edge = Mathf.Min(local, 1f - local);
            return 1f - Mathf.SmoothStep(0f, 1f, Mathf.Clamp01(edge / width));
        }

        /// <summary>A small raised dome, used for rivets and (inverted) for perforations.</summary>
        private static float Rivet(float u, float v, float cx, float cy, float radius = 0.035f)
        {
            float distance = Vector2.Distance(new Vector2(u, v), new Vector2(cx, cy));
            return Mathf.SmoothStep(0f, 1f, Mathf.Clamp01((radius - distance) / radius)) * 0.05f;
        }

        /// <summary>
        /// A greyscale detail map centred on 1.0: recesses darken, high points lighten, with
        /// slow blotching so no two areas match. Multiplied by the material tint, which is
        /// where the actual surface colour comes from.
        /// </summary>
        private static Texture2D BuildAlbedo(System.Func<float, float, float> height, float contrast)
        {
            Texture2D texture = NewTexture("ProcAlbedo", true);
            Color[] pixels = new Color[Size * Size];
            for (int y = 0; y < Size; y++)
            {
                for (int x = 0; x < Size; x++)
                {
                    float u = x / (float)Size;
                    float v = y / (float)Size;
                    float h = height(u, v);

                    float shade = Mathf.Lerp(1f - contrast, 1f + contrast * 0.45f, Mathf.Clamp01(h));
                    // Slow blotches of grime, so large surfaces are not uniform.
                    shade *= Mathf.Lerp(0.90f, 1.06f, Mathf.PerlinNoise(u * 3.5f + 11f, v * 3.5f + 7f));

                    pixels[y * Size + x] = new Color(shade, shade, shade, 1f);
                }
            }
            texture.SetPixels(pixels);
            texture.Apply(true);
            return texture;
        }

        /// <summary>
        /// Normal map derived from the height field by central difference. Written in the
        /// Standard shader's expected form: xy in the alpha and green channels.
        /// </summary>
        private static Texture2D BuildNormal(System.Func<float, float, float> height, float strength)
        {
            Texture2D texture = NewTexture("ProcNormal", false);
            Color[] pixels = new Color[Size * Size];
            float step = 1f / Size;
            for (int y = 0; y < Size; y++)
            {
                for (int x = 0; x < Size; x++)
                {
                    float u = x * step;
                    float v = y * step;
                    float dx = (height(u + step, v) - height(u - step, v)) * strength;
                    float dy = (height(u, v + step) - height(u, v - step)) * strength;

                    Vector3 normal = new Vector3(-dx, -dy, 1f).normalized;
                    // Unity's DXTnm layout: x in alpha, y in green, and the rest unused.
                    float nx = normal.x * 0.5f + 0.5f;
                    float ny = normal.y * 0.5f + 0.5f;
                    pixels[y * Size + x] = new Color(1f, ny, 1f, nx);
                }
            }
            texture.SetPixels(pixels);
            texture.Apply(true);
            return texture;
        }

        private static Texture2D NewTexture(string name, bool srgb)
        {
            Texture2D texture = new Texture2D(Size, Size, TextureFormat.RGBA32, true, !srgb);
            texture.name = name;
            texture.wrapMode = TextureWrapMode.Repeat;
            texture.filterMode = FilterMode.Trilinear;
            texture.anisoLevel = 4;
            return texture;
        }
    }
}
