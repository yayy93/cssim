using UnityEngine;
using UnityEngine.Rendering;

namespace Cssim.Sim
{
    /// <summary>
    /// Shared runtime materials. The shaders used here are pinned into the build by
    /// BuildSim, because a player only ships shaders that something references.
    /// </summary>
    public static class GameMaterials
    {
        /// <summary>
        /// World units covered by one tile of a generated texture. Every surface sets its
        /// tiling from its own size against this, so a seam is the same size on a wall as
        /// it is on the floor however the cube it sits on was scaled.
        /// </summary>
        public const float TextureWorldSize = 2.2f;

        private static Material wall;
        private static Material floor;
        private static Material ceiling;

        /// <summary>A wall segment is one cell wide and one storey tall, so its tiling is fixed.</summary>
        public static Material Wall => wall ??= Surfaced(
            new Color(0.66f, 0.68f, 0.73f), 0.20f, ProcTexture.WallAlbedo, ProcTexture.WallNormal,
            new Vector2((GameConfig.CellSize + 0.35f) / TextureWorldSize, GameConfig.WallHeight / TextureWorldSize));

        /// <summary>Fallback floor for callers that do not know their own span.</summary>
        public static Material Floor => floor ??= FloorFor(GameConfig.CellSize * 7f);

        /// <summary>Fallback ceiling, as above.</summary>
        public static Material Ceiling => ceiling ??= CeilingFor(GameConfig.CellSize * 7f);

        /// <summary>Floor plating tiled to cover <paramref name="span"/> world units.</summary>
        public static Material FloorFor(float span)
        {
            float repeats = Mathf.Max(1f, span / TextureWorldSize);
            return Surfaced(new Color(0.52f, 0.53f, 0.57f), 0.14f,
                ProcTexture.FloorAlbedo, ProcTexture.FloorNormal, new Vector2(repeats, repeats));
        }

        /// <summary>Ceiling tiles over the same span.</summary>
        public static Material CeilingFor(float span)
        {
            float repeats = Mathf.Max(1f, span / (TextureWorldSize * 1.6f));
            // Offices have pale acoustic ceilings, and a bright ceiling is most of what
            // stops a corridor reading as a cave.
            return Surfaced(new Color(0.86f, 0.87f, 0.90f), 0.07f,
                ProcTexture.CeilingAlbedo, ProcTexture.CeilingNormal, new Vector2(repeats, repeats));
        }

        /// <summary>
        /// Standard shader with a generated albedo and normal map. The tint multiplies the
        /// texture, so the palette stays where it was while the surface gains relief.
        /// </summary>
        public static Material Surfaced(Color tint, float smoothness, Texture albedo, Texture normal, Vector2 tiling)
        {
            Material material = new Material(Shader.Find("Standard"));
            material.color = tint;
            material.SetFloat("_Glossiness", smoothness);
            material.SetFloat("_Metallic", 0.04f);

            material.SetTexture("_MainTex", albedo);
            material.SetTextureScale("_MainTex", tiling);

            material.SetTexture("_BumpMap", normal);
            material.SetTextureScale("_BumpMap", tiling);
            material.SetFloat("_BumpScale", 1.15f);
            material.EnableKeyword("_NORMALMAP");
            return material;
        }

        public static Material Opaque(Color color, float smoothness)
        {
            Material material = new Material(Shader.Find("Standard"));
            material.color = color;
            material.SetFloat("_Glossiness", smoothness);
            material.SetFloat("_Metallic", 0.05f);
            return material;
        }

        /// <summary>Opaque, but lit as a dull metal: used for pipework, racks and trim.</summary>
        public static Material Metal(Color color, float smoothness, float metallic)
        {
            Material material = new Material(Shader.Find("Standard"));
            material.color = color;
            material.SetFloat("_Glossiness", smoothness);
            material.SetFloat("_Metallic", metallic);
            return material;
        }

        /// <summary>
        /// Unlit, alpha-blended, and tinted per particle by the system's own colour. Uses
        /// Sprites/Default because that shader is already pinned into the build.
        /// </summary>
        public static Material Particle(Color color)
        {
            Material material = new Material(Shader.Find("Sprites/Default"));
            material.color = color;
            return material;
        }

        /// <summary>An unlit slab of colour, used for anything that should read as a light source.</summary>
        public static Material Glow(Color color)
        {
            Material material = new Material(Shader.Find("Unlit/Color"));
            material.color = color;
            return material;
        }

        /// <summary>
        /// Lit surface that also emits. Unlike <see cref="Glow"/> this still takes shadow and
        /// shading, which is what a housing around a lamp needs.
        /// </summary>
        public static Material Emissive(Color color, Color emission)
        {
            Material material = new Material(Shader.Find("Standard"));
            material.color = color;
            material.SetFloat("_Glossiness", 0.5f);
            material.SetFloat("_Metallic", 0.1f);
            material.EnableKeyword("_EMISSION");
            material.SetColor("_EmissionColor", emission);
            material.globalIlluminationFlags = MaterialGlobalIlluminationFlags.RealtimeEmissive;
            return material;
        }

        /// <summary>
        /// Standard shader switched into its transparent mode. The keyword and blend-state
        /// dance is what the material inspector does when you pick "Transparent".
        /// </summary>
        public static Material Translucent(Color color, Color emission)
        {
            Material material = new Material(Shader.Find("Standard"));
            material.SetFloat("_Mode", 3f);
            material.SetInt("_SrcBlend", (int)BlendMode.SrcAlpha);
            material.SetInt("_DstBlend", (int)BlendMode.OneMinusSrcAlpha);
            material.SetInt("_ZWrite", 0);
            material.DisableKeyword("_ALPHATEST_ON");
            material.EnableKeyword("_ALPHABLEND_ON");
            material.DisableKeyword("_ALPHAPREMULTIPLY_ON");
            material.EnableKeyword("_EMISSION");
            material.SetColor("_EmissionColor", emission);
            material.renderQueue = 3000;
            material.color = color;
            return material;
        }
    }
}
