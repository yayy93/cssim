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
        private static Material wall;
        private static Material floor;
        private static Material ceiling;

        public static Material Wall => wall ??= Opaque(new Color(0.085f, 0.10f, 0.155f), 0.35f);

        public static Material Floor => floor ??= Opaque(new Color(0.04f, 0.05f, 0.08f), 0.2f);

        public static Material Ceiling => ceiling ??= Opaque(new Color(0.03f, 0.035f, 0.06f), 0.1f);

        public static Material Opaque(Color color, float smoothness)
        {
            Material material = new Material(Shader.Find("Standard"));
            material.color = color;
            material.SetFloat("_Glossiness", smoothness);
            material.SetFloat("_Metallic", 0.05f);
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
