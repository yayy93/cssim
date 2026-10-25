using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using UnityEditor;
using UnityEditor.Build.Reporting;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.SceneManagement;

namespace Cssim.SimEditor
{
    /// <summary>
    /// Batch-mode build entry point. Run from the repository root with build-sim.sh, which
    /// invokes: Unity -batchmode -quit -executeMethod Cssim.SimEditor.BuildSim.BuildWebGL
    /// </summary>
    public static class BuildSim
    {
        private const string ScenePath = "Assets/Scenes/Sim.unity";

        /// <summary>
        /// Runtime code creates its materials with Shader.Find, and a player only contains
        /// shaders something references. These must therefore be pinned into the build.
        /// </summary>
        private static readonly string[] RequiredShaders =
        {
            "Standard",
            "Unlit/Color",
            "UI/Default",
            "Sprites/Default"
        };

        [MenuItem("CSSIM/Build WebGL simulation")]
        public static void BuildWebGL()
        {
            try
            {
                string output = ResolveOutputPath();
                Debug.Log("[cssim] building WebGL simulation into: " + output);

                PinRequiredShaders();
                EnsurePostProcessResources();
                ConfigurePlayerSettings();
                string scene = EnsureScene();

                if (Directory.Exists(output))
                {
                    Directory.Delete(output, true);
                }
                Directory.CreateDirectory(output);

                BuildPlayerOptions options = new BuildPlayerOptions
                {
                    scenes = new[] { scene },
                    locationPathName = output,
                    target = BuildTarget.WebGL,
                    targetGroup = BuildTargetGroup.WebGL,
                    options = BuildOptions.None
                };

                BuildReport report = BuildPipeline.BuildPlayer(options);
                BuildSummary summary = report.summary;

                if (summary.result == BuildResult.Succeeded)
                {
                    Debug.Log(string.Format("[cssim] build succeeded: {0:N1} MB in {1:N0}s",
                        summary.totalSize / (1024f * 1024f), summary.totalTime.TotalSeconds));
                    Exit(0);
                }
                else
                {
                    Debug.LogError("[cssim] build result: " + summary.result +
                        " with " + summary.totalErrors + " error(s)");
                    Exit(1);
                }
            }
            catch (Exception ex)
            {
                Debug.LogError("[cssim] build threw: " + ex);
                Exit(1);
            }
        }

        /// <summary>Honours -buildOutput &lt;path&gt;, else writes into the Spring Boot static folder.</summary>
        private static string ResolveOutputPath()
        {
            string[] args = Environment.GetCommandLineArgs();
            for (int i = 0; i < args.Length - 1; i++)
            {
                if (args[i] == "-buildOutput")
                {
                    return Path.GetFullPath(args[i + 1]);
                }
            }

            // Application.dataPath is <repo>/sim-unity/Assets
            return Path.GetFullPath(Path.Combine(Application.dataPath, "../../src/main/resources/static/sim"));
        }

        private static string EnsureScene()
        {
            Directory.CreateDirectory(Path.Combine(Application.dataPath, "Scenes"));

            if (!File.Exists(ScenePath))
            {
                // An empty scene is all that is needed: SimBootstrap builds the room at runtime.
                Scene scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
                EditorSceneManager.SaveScene(scene, ScenePath);
                AssetDatabase.Refresh();
            }

            EditorBuildSettings.scenes = new[] { new EditorBuildSettingsScene(ScenePath, true) };
            return ScenePath;
        }

        private static void ConfigurePlayerSettings()
        {
            PlayerSettings.companyName = "CSSIM";
            PlayerSettings.productName = "Security Operations Simulation";
            PlayerSettings.runInBackground = true;

            // Plain uncompressed output, so Spring Boot can serve the files as static
            // resources without any Content-Encoding configuration.
            // Full-viewport page rather than the default letterboxed canvas.
            PlayerSettings.WebGL.template = "PROJECT:CssimConsole";
            PlayerSettings.WebGL.compressionFormat = WebGLCompressionFormat.Disabled;
            PlayerSettings.WebGL.decompressionFallback = false;
            PlayerSettings.WebGL.dataCaching = true;
            PlayerSettings.WebGL.linkerTarget = WebGLLinkerTarget.Wasm;
            PlayerSettings.WebGL.exceptionSupport = WebGLExceptionSupport.None;
            PlayerSettings.SetManagedStrippingLevel(
                UnityEditor.Build.NamedBuildTarget.WebGL, ManagedStrippingLevel.Low);
        }

        /// <summary>
        /// Copies the post-processing stack's resources asset out of the package and into
        /// Assets/Resources.
        ///
        /// PostProcessLayer needs that asset at runtime, and normally gets it from a field
        /// set in the inspector. This project has no authored scene to hold such a
        /// reference, so the asset has to reach the player some other way, and a Resources
        /// folder is the one route that does not need a scene. Copying it also drags the
        /// stack's shaders into the build, which Shader.Find alone would not do.
        /// </summary>
        private static void EnsurePostProcessResources()
        {
            const string source = "Packages/com.unity.postprocessing/PostProcessing/PostProcessResources.asset";
            const string folder = "Assets/Resources";
            const string destination = folder + "/PostProcessResources.asset";

            if (File.Exists(destination))
            {
                Debug.Log("[cssim] post-processing resources already present");
                return;
            }

            if (AssetDatabase.LoadAssetAtPath<UnityEngine.Object>(source) == null)
            {
                Debug.LogWarning("[cssim] post-processing package not found at " + source
                    + "; the build will run without post effects");
                return;
            }

            if (!Directory.Exists(folder))
            {
                Directory.CreateDirectory(folder);
                AssetDatabase.Refresh();
            }

            if (AssetDatabase.CopyAsset(source, destination))
            {
                AssetDatabase.SaveAssets();
                AssetDatabase.Refresh();
                Debug.Log("[cssim] copied post-processing resources into " + destination);
            }
            else
            {
                Debug.LogWarning("[cssim] could not copy post-processing resources");
            }
        }

        private static void PinRequiredShaders()
        {
            UnityEngine.Object graphicsSettings = AssetDatabase
                .LoadAllAssetsAtPath("ProjectSettings/GraphicsSettings.asset")
                .FirstOrDefault();

            if (graphicsSettings == null)
            {
                Debug.LogWarning("[cssim] GraphicsSettings.asset not found; runtime Shader.Find may fail");
                return;
            }

            SerializedObject serialized = new SerializedObject(graphicsSettings);
            SerializedProperty included = serialized.FindProperty("m_AlwaysIncludedShaders");
            if (included == null)
            {
                Debug.LogWarning("[cssim] m_AlwaysIncludedShaders not found");
                return;
            }

            List<string> present = new List<string>();
            for (int i = 0; i < included.arraySize; i++)
            {
                Shader existing = included.GetArrayElementAtIndex(i).objectReferenceValue as Shader;
                if (existing != null)
                {
                    present.Add(existing.name);
                }
            }

            foreach (string name in RequiredShaders)
            {
                if (present.Contains(name))
                {
                    continue;
                }

                Shader shader = Shader.Find(name);
                if (shader == null)
                {
                    Debug.LogWarning("[cssim] shader not found in editor: " + name);
                    continue;
                }

                included.InsertArrayElementAtIndex(included.arraySize);
                included.GetArrayElementAtIndex(included.arraySize - 1).objectReferenceValue = shader;
                Debug.Log("[cssim] pinned shader into build: " + name);
            }

            serialized.ApplyModifiedProperties();
            AssetDatabase.SaveAssets();
        }

        private static void Exit(int code)
        {
            if (Application.isBatchMode)
            {
                EditorApplication.Exit(code);
            }
        }
    }
}
