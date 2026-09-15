using System.Collections.Generic;
using System.Text;
using UnityEngine;
using UnityEngine.UI;

namespace Cssim.Sim
{
    /// <summary>
    /// Drives the secondary monitors: a scrolling event feed, an alert board, a node map and
    /// a traffic graph. All of it is invented on the spot for atmosphere. The addresses come
    /// from the RFC 5737 documentation ranges, so nothing here refers to a real host.
    /// </summary>
    public class AmbientFeeds : MonoBehaviour
    {
        private const int FeedLines = 16;
        private const float FeedInterval = 0.45f;
        private const int TrafficBars = 26;

        private static readonly string[] Sources =
        {
            "198.51.100.23", "198.51.100.77", "203.0.113.45", "203.0.113.9",
            "192.0.2.14", "192.0.2.88", "203.0.113.201", "198.51.100.5"
        };

        private static readonly string[] Hosts =
        {
            "FS-01", "WEB-03", "DC-01", "MAIL-02", "WKS-114", "WKS-207", "VPN-GW", "SQL-04"
        };

        private static readonly string[] Events =
        {
            "auth.success user=j.okafor",
            "auth.failure user=admin",
            "tls.handshake ok",
            "dns.query type=A",
            "http.request 200 /api/health",
            "http.request 404 /wp-admin",
            "firewall.allow proto=tcp",
            "firewall.deny proto=udp",
            "edr.scan clean",
            "smb.session opened",
            "cert.expiry check ok",
            "backup.job complete"
        };

        private readonly Queue<string> feedLines = new Queue<string>();
        private Text feedText;
        private Text alertsValue;
        private Text eventsValue;
        private Text threatValue;
        private Image[] trafficBars;
        private Image[] mapNodes;

        private float nextFeed;
        private int eventCount = 84213;
        private int openAlerts = 3;

        public void Attach(ScreenSurface feed, ScreenSurface alerts, ScreenSurface map, ScreenSurface traffic)
        {
            BuildFeed(feed);
            BuildAlerts(alerts);
            BuildMap(map);
            BuildTraffic(traffic);
        }

        // ------------------------------------------------------------------ construction

        private static Text Heading(ScreenSurface screen, string title, Color accent)
        {
            RectTransform content = screen.Content(26f);

            Image bar = UiKit.Block("HeaderBar", content, accent);
            UiKit.Place(bar.rectTransform, 0f, 0f, screen.Surface.sizeDelta.x, 4f);
            bar.raycastTarget = false;

            Text label = UiKit.Label("Heading", content, title, 22, accent, TextAnchor.UpperLeft, FontStyle.Bold);
            UiKit.Place(label.rectTransform, 0f, 16f, screen.Surface.sizeDelta.x, 30f);
            label.raycastTarget = false;
            return label;
        }

        private void BuildFeed(ScreenSurface screen)
        {
            Heading(screen, "LIVE EVENT FEED", UiKit.Cyan);
            RectTransform content = screen.Content(26f);

            feedText = UiKit.Label("Feed", content, "", 17, UiKit.TextDim);
            UiKit.Place(feedText.rectTransform, 0f, 58f,
                screen.Surface.sizeDelta.x - 52f, screen.Surface.sizeDelta.y - 90f);
            feedText.lineSpacing = 1.15f;
            feedText.raycastTarget = false;

            for (int i = 0; i < FeedLines; i++)
            {
                feedLines.Enqueue(NextEventLine());
            }
            RenderFeed();
        }

        private void BuildAlerts(ScreenSurface screen)
        {
            Heading(screen, "ALERT BOARD", UiKit.Pink);
            RectTransform content = screen.Content(26f);
            float width = screen.Surface.sizeDelta.x - 52f;

            alertsValue = Stat(content, "OPEN ALERTS", "3", 62f, width, UiKit.Pink);
            eventsValue = Stat(content, "EVENTS TODAY", "84,213", 178f, width, UiKit.Cyan);
            threatValue = Stat(content, "THREAT LEVEL", "ELEVATED", 294f, width, UiKit.Warn);
        }

        private static Text Stat(RectTransform parent, string caption, string value, float y, float width, Color color)
        {
            Text captionText = UiKit.Label("Caption", parent, caption, 15, UiKit.TextDim);
            UiKit.Place(captionText.rectTransform, 0f, y, width, 22f);
            captionText.raycastTarget = false;

            Text valueText = UiKit.Label("Value", parent, value, 44, color, TextAnchor.UpperLeft, FontStyle.Bold);
            UiKit.Place(valueText.rectTransform, 0f, y + 24f, width, 58f);
            valueText.raycastTarget = false;
            return valueText;
        }

        private void BuildMap(ScreenSurface screen)
        {
            Heading(screen, "NETWORK SEGMENTS", UiKit.Indigo);
            RectTransform content = screen.Content(24f);

            float width = screen.Surface.sizeDelta.x - 48f;
            float height = screen.Surface.sizeDelta.y - 110f;
            mapNodes = new Image[22];

            Random.InitState(20260908);
            for (int i = 0; i < mapNodes.Length; i++)
            {
                Image node = UiKit.Block("Node", content, UiKit.Indigo);
                float x = Random.Range(10f, width - 24f);
                float y = Random.Range(66f, height);
                UiKit.Place(node.rectTransform, x, y, 11f, 11f);
                node.raycastTarget = false;
                mapNodes[i] = node;
            }
        }

        private void BuildTraffic(ScreenSurface screen)
        {
            Heading(screen, "EGRESS THROUGHPUT", UiKit.Cyan);
            RectTransform content = screen.Content(24f);

            float width = screen.Surface.sizeDelta.x - 48f;
            float baseline = screen.Surface.sizeDelta.y - 60f;
            float barWidth = width / TrafficBars;

            trafficBars = new Image[TrafficBars];
            for (int i = 0; i < TrafficBars; i++)
            {
                Image bar = UiKit.Block("Bar", content, UiKit.Cyan);
                bar.rectTransform.anchorMin = new Vector2(0f, 0f);
                bar.rectTransform.anchorMax = new Vector2(0f, 0f);
                bar.rectTransform.pivot = new Vector2(0f, 0f);
                bar.rectTransform.anchoredPosition = new Vector2(i * barWidth, 0f);
                bar.rectTransform.sizeDelta = new Vector2(barWidth - 3f, 20f);
                bar.raycastTarget = false;
                trafficBars[i] = bar;
            }
            // baseline is implicit: bars grow from the bottom of the content area.
            _ = baseline;
        }

        // ------------------------------------------------------------------ animation

        private void Update()
        {
            if (Time.time < nextFeed)
            {
                AnimateTraffic();
                return;
            }
            nextFeed = Time.time + FeedInterval;

            feedLines.Enqueue(NextEventLine());
            while (feedLines.Count > FeedLines)
            {
                feedLines.Dequeue();
            }
            RenderFeed();

            eventCount += Random.Range(3, 27);
            if (eventsValue != null)
            {
                eventsValue.text = eventCount.ToString("N0");
            }

            if (Random.value < 0.06f)
            {
                openAlerts = Mathf.Clamp(openAlerts + (Random.value < 0.5f ? -1 : 1), 0, 12);
                if (alertsValue != null)
                {
                    alertsValue.text = openAlerts.ToString();
                }
                if (threatValue != null)
                {
                    threatValue.text = openAlerts >= 6 ? "HIGH" : openAlerts >= 3 ? "ELEVATED" : "GUARDED";
                    threatValue.color = openAlerts >= 6 ? UiKit.Bad : openAlerts >= 3 ? UiKit.Warn : UiKit.Ok;
                }
            }

            PulseMap();
            AnimateTraffic();
        }

        private void AnimateTraffic()
        {
            if (trafficBars == null)
            {
                return;
            }
            for (int i = 0; i < trafficBars.Length; i++)
            {
                float wave = Mathf.PerlinNoise(i * 0.28f, Time.time * 0.55f);
                float height = 16f + wave * 150f;
                Vector2 size = trafficBars[i].rectTransform.sizeDelta;
                trafficBars[i].rectTransform.sizeDelta = new Vector2(size.x, height);
                trafficBars[i].color = Color.Lerp(UiKit.Indigo, UiKit.Cyan, wave);
            }
        }

        private void PulseMap()
        {
            if (mapNodes == null)
            {
                return;
            }
            for (int i = 0; i < mapNodes.Length; i++)
            {
                bool hot = Random.value < 0.08f;
                mapNodes[i].color = hot ? UiKit.Pink : Color.Lerp(UiKit.Indigo, UiKit.Cyan, Random.value * 0.6f);
            }
        }

        private void RenderFeed()
        {
            if (feedText == null)
            {
                return;
            }
            StringBuilder builder = new StringBuilder();
            foreach (string line in feedLines)
            {
                builder.AppendLine(line);
            }
            feedText.text = builder.ToString();
        }

        private static string NextEventLine()
        {
            string stamp = System.DateTime.Now.AddSeconds(-Random.Range(0, 4)).ToString("HH:mm:ss");
            string source = Sources[Random.Range(0, Sources.Length)];
            string host = Hosts[Random.Range(0, Hosts.Length)];
            string message = Events[Random.Range(0, Events.Length)];
            return stamp + "  " + host.PadRight(7) + " " + source.PadRight(15) + " " + message;
        }
    }
}
