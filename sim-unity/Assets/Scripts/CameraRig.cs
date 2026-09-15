using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>
    /// A seated operator's viewpoint. The camera drifts with the mouse rather than locking
    /// the pointer, so the on-screen controls stay clickable while the view still feels alive.
    /// </summary>
    public class CameraRig : MonoBehaviour
    {
        private const float YawRange = 9f;
        private const float PitchRange = 5f;
        private const float Smoothing = 3.5f;

        /// <summary>
        /// Fraction of the viewport, measured from the centre, in which the camera does not
        /// move at all. Without it, reaching for a button on the main console turns the head
        /// and drags that button out from under the cursor.
        /// </summary>
        private const float DeadZone = 0.45f;

        private Vector3 homePosition;
        private Quaternion homeRotation;
        private Vector3 currentOffset;

        private void Start()
        {
            homePosition = transform.localPosition;
            homeRotation = transform.localRotation;
        }

        private void Update()
        {
            // Mouse position as -1..1 across the viewport.
            float x = 0f;
            float y = 0f;
            if (Screen.width > 0 && Screen.height > 0)
            {
                x = Mathf.Clamp((Input.mousePosition.x / Screen.width) * 2f - 1f, -1f, 1f);
                y = Mathf.Clamp((Input.mousePosition.y / Screen.height) * 2f - 1f, -1f, 1f);
            }

            Vector3 target = new Vector3(-Beyond(y) * PitchRange, Beyond(x) * YawRange, 0f);
            currentOffset = Vector3.Lerp(currentOffset, target, Time.deltaTime * Smoothing);

            transform.localRotation = homeRotation * Quaternion.Euler(currentOffset);
            // A touch of head movement to go with the look.
            transform.localPosition = homePosition + new Vector3(currentOffset.y * 0.004f, -currentOffset.x * 0.003f, 0f);
        }

        /// <summary>Maps the part of an axis outside the dead zone back onto -1..1.</summary>
        private static float Beyond(float value)
        {
            float magnitude = Mathf.Abs(value);
            if (magnitude <= DeadZone)
            {
                return 0f;
            }
            return Mathf.Sign(value) * (magnitude - DeadZone) / (1f - DeadZone);
        }
    }
}
