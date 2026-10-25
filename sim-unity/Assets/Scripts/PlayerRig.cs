using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>
    /// First-person movement. The pointer is locked while exploring and released whenever a
    /// question is on screen, so the same mouse both steers and answers.
    /// </summary>
    public class PlayerRig : MonoBehaviour
    {
        private const float MoveSpeed = 5.2f;
        private const float LookSpeed = 2.6f;
        private const float Gravity = -18f;
        private const float EyeHeight = 1.62f;
        private const float MaxPitch = 78f;

        /// <summary>Vertical travel of the head at a full walking stride, in metres.</summary>
        private const float BobHeight = 0.045f;

        /// <summary>Strides per second at full speed.</summary>
        private const float BobRate = 8.4f;

        public Camera Eye { get; private set; }

        /// <summary>False while a question, transition or end screen is showing.</summary>
        public bool CanMove { get; set; } = true;

        private CharacterController controller;
        private float pitch;
        private float verticalSpeed;
        private float bobPhase;
        private float bobAmount;

        public static PlayerRig Create(Transform parent)
        {
            GameObject body = new GameObject("Player");
            body.transform.SetParent(parent, false);

            CharacterController controller = body.AddComponent<CharacterController>();
            controller.height = 1.8f;
            controller.radius = 0.35f;
            controller.center = new Vector3(0f, 0.9f, 0f);
            controller.slopeLimit = 45f;
            controller.stepOffset = 0.4f;

            GameObject eye = new GameObject("Eye");
            eye.transform.SetParent(body.transform, false);
            eye.transform.localPosition = new Vector3(0f, EyeHeight, 0f);

            Camera camera = eye.AddComponent<Camera>();
            camera.clearFlags = CameraClearFlags.SolidColor;
            camera.backgroundColor = new Color(0.54f, 0.57f, 0.62f);
            camera.fieldOfView = 68f;
            camera.nearClipPlane = 0.05f;
            camera.farClipPlane = 90f;

            // A lamp on the player, so corridors reveal themselves as they are explored.
            Light torch = eye.AddComponent<Light>();
            torch.type = LightType.Point;
            torch.color = new Color(0.86f, 0.90f, 1f);
            torch.range = 9f;
            torch.intensity = 0.16f;

            PostFx.Attach(camera);

            PlayerRig rig = body.AddComponent<PlayerRig>();
            rig.controller = controller;
            rig.Eye = camera;
            return rig;
        }

        /// <summary>Drops the player at a world position, clearing any momentum and look angle.</summary>
        public void PlaceAt(Vector3 position, float yaw)
        {
            controller.enabled = false;
            transform.position = position;
            transform.rotation = Quaternion.Euler(0f, yaw, 0f);
            controller.enabled = true;

            pitch = 0f;
            verticalSpeed = 0f;
            bobPhase = 0f;
            bobAmount = 0f;
            Eye.transform.localRotation = Quaternion.identity;
            Eye.transform.localPosition = new Vector3(0f, EyeHeight, 0f);
        }

        public void LockPointer(bool locked)
        {
            Cursor.lockState = locked ? CursorLockMode.Locked : CursorLockMode.None;
            Cursor.visible = !locked;
        }

        private void Update()
        {
            if (!CanMove)
            {
                return;
            }

            if (Cursor.lockState == CursorLockMode.Locked)
            {
                float yaw = Input.GetAxisRaw("Mouse X") * LookSpeed;
                pitch = Mathf.Clamp(pitch - Input.GetAxisRaw("Mouse Y") * LookSpeed, -MaxPitch, MaxPitch);
                transform.Rotate(0f, yaw, 0f);
                Eye.transform.localRotation = Quaternion.Euler(pitch, 0f, 0f);
            }

            Vector3 wish = transform.right * Input.GetAxisRaw("Horizontal")
                + transform.forward * Input.GetAxisRaw("Vertical");
            if (wish.sqrMagnitude > 1f)
            {
                wish.Normalize();
            }

            verticalSpeed = controller.isGrounded ? -1f : verticalSpeed + Gravity * Time.deltaTime;
            Vector3 motion = wish * MoveSpeed + Vector3.up * verticalSpeed;
            controller.Move(motion * Time.deltaTime);

            ApplyHeadBob(wish.sqrMagnitude > 0.01f && controller.isGrounded);
        }

        /// <summary>
        /// A walking cycle in the camera: the head rises twice per stride and rolls slightly
        /// into each step. It eases in and out rather than switching on, so stopping does not
        /// snap the view. Small numbers on purpose — enough to feel, not enough to notice.
        /// </summary>
        private void ApplyHeadBob(bool walking)
        {
            bobAmount = Mathf.MoveTowards(bobAmount, walking ? 1f : 0f, Time.deltaTime * 4.5f);
            if (bobAmount <= 0.0001f)
            {
                Eye.transform.localPosition = new Vector3(0f, EyeHeight, 0f);
                return;
            }

            bobPhase += Time.deltaTime * BobRate * (walking ? 1f : 0.5f);

            float rise = Mathf.Sin(bobPhase) * BobHeight * bobAmount;
            float sway = Mathf.Cos(bobPhase * 0.5f) * BobHeight * 0.6f * bobAmount;

            Eye.transform.localPosition = new Vector3(sway, EyeHeight + rise, 0f);
            Eye.transform.localRotation = Quaternion.Euler(pitch, 0f, -sway * 18f);
        }
    }
}
