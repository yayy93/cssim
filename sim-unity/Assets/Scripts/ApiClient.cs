using System;
using System.Collections;
using System.Text;
using UnityEngine;
using UnityEngine.Networking;

namespace Cssim.Sim
{
    /// <summary>
    /// Talks to the Spring Boot REST API. The build is served from the same origin as the
    /// API (Spring Boot hosts it under /sim), so the browser attaches the existing session
    /// cookie automatically and the simulation needs no login of its own.
    /// </summary>
    public class ApiClient : MonoBehaviour
    {
        /// <summary>Used when running in the editor, where there is no hosting page.</summary>
        public const string EditorFallbackOrigin = "http://localhost:8001";

        private string origin;

        public string LastError { get; private set; }

        public int LastStatus { get; private set; }

        private void Awake()
        {
            origin = ResolveOrigin();
            Debug.Log("[cssim] API origin: " + origin);
        }

        /// <summary>
        /// In a WebGL build the page URL gives the origin to call. Anywhere else (the editor)
        /// we fall back to a local server.
        /// </summary>
        private static string ResolveOrigin()
        {
            string absolute = Application.absoluteURL;
            if (string.IsNullOrEmpty(absolute))
            {
                return EditorFallbackOrigin;
            }

            try
            {
                Uri uri = new Uri(absolute);
                return uri.Scheme + "://" + uri.Authority;
            }
            catch (UriFormatException)
            {
                return EditorFallbackOrigin;
            }
        }

        /// <summary>Reads a query parameter from the hosting page URL, e.g. ?labId=abc.</summary>
        public static string QueryParam(string key)
        {
            string absolute = Application.absoluteURL;
            if (string.IsNullOrEmpty(absolute) || !absolute.Contains("?"))
            {
                return null;
            }

            string query = absolute.Substring(absolute.IndexOf('?') + 1);
            foreach (string pair in query.Split('&'))
            {
                string[] parts = pair.Split('=');
                if (parts.Length == 2 && parts[0] == key)
                {
                    return UnityWebRequest.UnEscapeURL(parts[1]);
                }
            }
            return null;
        }

        public IEnumerator Get<T>(string path, Action<T> onSuccess)
        {
            using (UnityWebRequest request = UnityWebRequest.Get(origin + path))
            {
                yield return Send(request, onSuccess);
            }
        }

        /// <summary>GET returning a JSON array, which JsonUtility cannot parse at the top level.</summary>
        public IEnumerator GetArray<T>(string path, Action<T[]> onSuccess)
        {
            using (UnityWebRequest request = UnityWebRequest.Get(origin + path))
            {
                yield return Send<object>(request, null, raw =>
                {
                    onSuccess(FromJsonArray<T>(raw));
                });
            }
        }

        public IEnumerator Post<T>(string path, object body, Action<T> onSuccess)
        {
            string json = body == null ? "{}" : JsonUtility.ToJson(body);
            using (UnityWebRequest request = new UnityWebRequest(origin + path, "POST"))
            {
                request.uploadHandler = new UploadHandlerRaw(Encoding.UTF8.GetBytes(json));
                request.downloadHandler = new DownloadHandlerBuffer();
                request.SetRequestHeader("Content-Type", "application/json");
                yield return Send(request, onSuccess);
            }
        }

        private IEnumerator Send<T>(UnityWebRequest request, Action<T> onSuccess, Action<string> onRaw = null)
        {
            LastError = null;
            LastStatus = 0;

            yield return request.SendWebRequest();

            LastStatus = (int)request.responseCode;
            string text = request.downloadHandler != null ? request.downloadHandler.text : null;

            if (request.result != UnityWebRequest.Result.Success)
            {
                LastError = DescribeFailure(request, text);
                Debug.LogWarning("[cssim] " + request.method + " " + request.url + " -> " + LastError);
                yield break;
            }

            if (onRaw != null)
            {
                onRaw(text);
                yield break;
            }

            if (onSuccess != null)
            {
                T parsed;
                try
                {
                    parsed = JsonUtility.FromJson<T>(text);
                }
                catch (Exception ex)
                {
                    LastError = "Could not read the server response: " + ex.Message;
                    yield break;
                }
                onSuccess(parsed);
            }
        }

        /// <summary>Turns a failed request into something worth showing on screen.</summary>
        private string DescribeFailure(UnityWebRequest request, string text)
        {
            if (request.responseCode == 401)
            {
                return "Not signed in.";
            }

            if (!string.IsNullOrEmpty(text) && text.TrimStart().StartsWith("{"))
            {
                try
                {
                    ApiErrorDto error = JsonUtility.FromJson<ApiErrorDto>(text);
                    if (error != null && !string.IsNullOrEmpty(error.message))
                    {
                        return error.message;
                    }
                }
                catch (Exception)
                {
                    // Fall through to the transport error below.
                }
            }

            return string.IsNullOrEmpty(request.error) ? "Request failed." : request.error;
        }

        // JsonUtility fills this by reflection, which the compiler cannot see.
#pragma warning disable 649
        [Serializable]
        private class ArrayWrapper<T>
        {
            public T[] items;
        }
#pragma warning restore 649

        private static T[] FromJsonArray<T>(string json)
        {
            if (string.IsNullOrEmpty(json))
            {
                return new T[0];
            }
            ArrayWrapper<T> wrapper = JsonUtility.FromJson<ArrayWrapper<T>>("{\"items\":" + json + "}");
            return wrapper != null && wrapper.items != null ? wrapper.items : new T[0];
        }
    }
}
