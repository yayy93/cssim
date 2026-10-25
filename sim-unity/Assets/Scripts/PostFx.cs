using UnityEngine;
using UnityEngine.Rendering.PostProcessing;

namespace Cssim.Sim
{
    /// <summary>
    /// Screen-space finishing for the escape run, built from Unity's Post Processing Stack
    /// v2 (com.unity.postprocessing).
    ///
    /// Ambient occlusion is the reason this exists. Without it nothing in the level casts
    /// any contact shadow, so a desk standing on the floor looks like a desk hovering just
    /// above it. Everything else here is restraint: a little bloom on the light fixtures,
    /// a gentle lift in contrast, and a vignette to stop the corners reading flat.
    ///
    /// The stack needs its PostProcessResources asset at runtime. BuildSim copies that out
    /// of the package into Assets/Resources so it can be loaded from a build that has no
    /// authored scene to hold a reference to it.
    /// </summary>
    public static class PostFx
    {
        /// <summary>Resources path, matching where BuildSim puts the copy.</summary>
        public const string ResourcesName = "PostProcessResources";

        /// <summary>
        /// Attaches the stack to <paramref name="camera"/>. Returns false, having changed
        /// nothing, if the resources asset is missing — the game then renders exactly as it
        /// did before rather than failing to start.
        /// </summary>
        public static bool Attach(Camera camera)
        {
            if (camera == null)
            {
                return false;
            }

            PostProcessResources resources = Resources.Load<PostProcessResources>(ResourcesName);
            if (resources == null)
            {
                Debug.LogWarning("[cssim] post-processing resources not found; running without post effects");
                return false;
            }

            PostProcessLayer layer = camera.gameObject.AddComponent<PostProcessLayer>();
            layer.Init(resources);
            layer.volumeTrigger = camera.transform;
            layer.volumeLayer = ~0;
            // Post-processing renders through an offscreen target, which drops the MSAA set
            // in the quality level, so the anti-aliasing has to come from the stack instead.
            layer.antialiasingMode = PostProcessLayer.Antialiasing.FastApproximateAntialiasing;
            layer.fastApproximateAntialiasing.fastMode = true;

            GameObject holder = new GameObject("PostFxVolume");
            holder.transform.SetParent(camera.transform, false);
            PostProcessVolume volume = holder.AddComponent<PostProcessVolume>();
            volume.isGlobal = true;
            volume.priority = 100f;
            volume.profile = BuildProfile();
            return true;
        }

        private static PostProcessProfile BuildProfile()
        {
            PostProcessProfile profile = ScriptableObject.CreateInstance<PostProcessProfile>();

            // Scalable Ambient Obscurance: the forward-rendering mode, and the only one that
            // works here. Multi-scale volumetric obscurance needs deferred.
            AmbientOcclusion ao = profile.AddSettings<AmbientOcclusion>();
            ao.enabled.Override(true);
            ao.mode.Override(AmbientOcclusionMode.ScalableAmbientObscurance);
            ao.intensity.Override(1.15f);
            ao.radius.Override(0.70f);
            ao.quality.Override(AmbientOcclusionQuality.Medium);
            ao.color.Override(new Color(0.05f, 0.06f, 0.10f));

            // Threshold sits above the walls so only the light fixtures and the pickups bloom.
            Bloom bloom = profile.AddSettings<Bloom>();
            bloom.enabled.Override(true);
            bloom.intensity.Override(1.6f);
            bloom.threshold.Override(1.05f);
            bloom.softKnee.Override(0.6f);
            bloom.diffusion.Override(6.5f);
            bloom.fastMode.Override(true);

            ColorGrading grading = profile.AddSettings<ColorGrading>();
            grading.enabled.Override(true);
            grading.gradingMode.Override(GradingMode.LowDefinitionRange);
            grading.contrast.Override(5f);
            grading.saturation.Override(-2f);
            grading.temperature.Override(-1f);

            Vignette vignette = profile.AddSettings<Vignette>();
            vignette.enabled.Override(true);
            vignette.intensity.Override(0.28f);
            vignette.smoothness.Override(0.45f);

            return profile;
        }
    }
}
