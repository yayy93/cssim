using UnityEngine;
using UnityEngine.EventSystems;

namespace Cssim.Sim
{
    /// <summary>
    /// Entry point. The build ships an empty scene and everything below is constructed at
    /// startup, which keeps the repository free of binary scene and prefab assets.
    ///
    /// Two modes share the build: the escape run by default, and the seated SOC console at
    /// <c>/sim/index.html?mode=console</c>, which walks a single lab as a normal attempt.
    /// </summary>
    public static class SimBootstrap
    {
        private static bool started;

        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        private static void Boot()
        {
            if (started)
            {
                return;
            }
            started = true;

            GameObject rig = new GameObject("SimRig");
            Object.DontDestroyOnLoad(rig);
            CreateEventSystem(rig.transform);

            ApiClient api = rig.AddComponent<ApiClient>();

            if (ApiClient.QueryParam("mode") == "console")
            {
                BootConsole(rig, api);
            }
            else
            {
                BootEscapeRun(rig, api);
            }
        }

        /// <summary>The maze escape: player, HUD, question modal and the director.</summary>
        private static void BootEscapeRun(GameObject rig, ApiClient api)
        {
            PlayerRig player = PlayerRig.Create(rig.transform);

            GameHud hud = rig.AddComponent<GameHud>();
            hud.Build(rig.transform);

            QuestionPanel panel = rig.AddComponent<QuestionPanel>();
            panel.Build(rig.transform, api);

            QuestionBank bank = rig.AddComponent<QuestionBank>();

            GameDirector director = rig.AddComponent<GameDirector>();
            director.Begin(api, bank, panel, hud, player);
        }

        /// <summary>The original seated console, kept for walking a lab screen by screen.</summary>
        private static void BootConsole(GameObject rig, ApiClient api)
        {
            SocRoomBuilder room = new SocRoomBuilder();
            room.Build();

            Camera camera = CreateConsoleCamera(rig.transform);
            room.MainScreen.Canvas.worldCamera = camera;

            AmbientFeeds feeds = rig.AddComponent<AmbientFeeds>();
            feeds.Attach(room.FeedScreen, room.AlertScreen, room.MapScreen, room.TrafficScreen);

            SimController controller = rig.AddComponent<SimController>();
            controller.Begin(api, room.MainScreen);
        }

        private static Camera CreateConsoleCamera(Transform parent)
        {
            GameObject cameraObject = new GameObject("OperatorCamera");
            cameraObject.transform.SetParent(parent, false);
            // Seated back from the desk. The bank sits above eye level, so the camera
            // pitches up (negative X) rather than down at the desktop.
            cameraObject.transform.localPosition = new Vector3(0f, 1.52f, -1.45f);
            cameraObject.transform.localEulerAngles = new Vector3(-4.5f, 0f, 0f);

            Camera camera = cameraObject.AddComponent<Camera>();
            camera.clearFlags = CameraClearFlags.SolidColor;
            camera.backgroundColor = UiKit.Ink;
            camera.fieldOfView = 60f;
            camera.nearClipPlane = 0.05f;
            camera.farClipPlane = 60f;

            cameraObject.AddComponent<CameraRig>();
            return camera;
        }

        private static void CreateEventSystem(Transform parent)
        {
            if (Object.FindAnyObjectByType<EventSystem>() != null)
            {
                return;
            }

            GameObject events = new GameObject("EventSystem");
            events.transform.SetParent(parent, false);
            events.AddComponent<EventSystem>();
            events.AddComponent<StandaloneInputModule>();
        }
    }
}
