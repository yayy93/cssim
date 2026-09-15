using System.Collections;
using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>
    /// Runs the escape: three maze floors and then the boss. Owns score, health, lives and
    /// level progression, and decides what a right or wrong answer costs in each context.
    /// </summary>
    public class GameDirector : MonoBehaviour
    {
        private ApiClient api;
        private QuestionBank bank;
        private QuestionPanel panel;
        private GameHud hud;
        private PlayerRig player;

        private MazeLevel maze;
        private BossArena boss;

        private int level = 1;
        private int levelsCleared;
        private int score;
        private int hp = GameConfig.PlayerMaxHp;
        private int lives = GameConfig.StartingLives;
        private bool keyHeld;
        private bool running;
        private bool bossEngaged;
        private bool awaitingStart = true;

        private Barrier pendingBarrier;
        private bool debug;
        private Vector2Int lastCell = new Vector2Int(-99, -99);
        private float nextPosLog;

        public void Begin(ApiClient client, QuestionBank questionBank, QuestionPanel questionPanel,
            GameHud gameHud, PlayerRig playerRig)
        {
            debug = ApiClient.QueryParam("debug") == "1";
            api = client;
            bank = questionBank;
            panel = questionPanel;
            hud = gameHud;
            player = playerRig;
            StartCoroutine(Boot());
        }

        private IEnumerator Boot()
        {
            hud.SetHint("Loading questions...");
            player.CanMove = false;

            yield return bank.Load(api);

            if (!bank.Ready)
            {
                hud.ShowEnd("Cannot start", UiKit.Bad, 0,
                    bank.Error + "\n\nSign in to the web application in this browser, then reload.",
                    () => Application.OpenURL("/"));
                yield break;
            }

            StartRun();
        }

        // ------------------------------------------------------------------ run control

        private void StartRun()
        {
            score = 0;
            lives = GameConfig.StartingLives;

            // ?level=N starts the run on a chosen floor, for demonstrating a later level
            // without replaying the earlier ones. Damage scales as if those floors were cleared.
            int start = Mathf.Clamp(ParseLevel(ApiClient.QueryParam("level")), 1, GameConfig.BossLevel);
            levelsCleared = start - 1;
            level = start;

            hud.HideEnd();
            EnterLevel(level);
        }

        private static int ParseLevel(string raw)
        {
            return int.TryParse(raw, out int value) ? value : 1;
        }

        private void EnterLevel(int target)
        {
            TearDown();

            level = target;
            hp = GameConfig.PlayerMaxHp;
            keyHeld = false;
            bossEngaged = false;
            running = true;

            bool bossFloor = level >= GameConfig.BossLevel;
            if (bossFloor)
            {
                boss = new BossArena();
                boss.Build();
                player.PlaceAt(boss.StartPosition, 0f);
                hud.ShowBanner("FINAL FLOOR", UiKit.Bad, 2.6f);
                hud.SetHint("Approach the sentinel. Right answers hit it for "
                    + GameConfig.PlayerDamage(levelsCleared) + ".");
            }
            else
            {
                maze = new MazeLevel(level);
                maze.Build();
                player.PlaceAt(maze.StartPosition, maze.StartFacing);
                hud.ShowBanner("LEVEL " + level, UiKit.Violet, 2.2f);
                hud.SetHint("Find the access key, then reach the firewall.");
            }

            if (debug)
            {
                Debug.Log($"[cssim] enter level={level} hp={hp} lives={lives} score={score}");
            }

            hud.SetLevel(level, bossFloor);
            hud.SetKey(false, bossFloor);
            hud.SetScore(score);
            hud.SetHealth(hp, lives);

            awaitingStart = true;
            player.CanMove = false;
            player.LockPointer(false);
            hud.SetHint("Click to take control.  WASD to move, mouse to look.");
        }

        private void TearDown()
        {
            if (maze != null)
            {
                maze.Destroy();
                maze = null;
            }
            if (boss != null)
            {
                boss.Destroy();
                boss = null;
            }
            pendingBarrier = null;
        }

        // ------------------------------------------------------------------ per frame

        private void Update()
        {
            if (awaitingStart)
            {
                if (Input.GetMouseButtonDown(0) && !panel.IsOpen)
                {
                    awaitingStart = false;
                    player.CanMove = true;
                    player.LockPointer(true);
                    hud.SetHint(level >= GameConfig.BossLevel
                        ? "Approach the sentinel."
                        : keyHeld ? "Head for the firewall." : "Find the access key.");
                }
                return;
            }

            if (!running || panel.IsOpen)
            {
                return;
            }

            if (level >= GameConfig.BossLevel)
            {
                UpdateBossFloor();
            }
            else
            {
                UpdateMazeFloor();
            }
        }

        private void UpdateMazeFloor()
        {
            Vector3 here = player.transform.position;

            if (debug && Time.time > nextPosLog)
            {
                nextPosLog = Time.time + 0.5f;
                Debug.Log($"[cssim] pos {here.x:F1},{here.z:F1} yaw {player.transform.eulerAngles.y:F0} " +
                    $"axes {Input.GetAxisRaw("Horizontal"):F0},{Input.GetAxisRaw("Vertical"):F0}");
            }

            if (debug)
            {
                Vector2Int cell = maze.Grid.WorldToCell(here);
                if (cell != lastCell)
                {
                    lastCell = cell;
                    Debug.Log($"[cssim] cell {cell.x},{cell.y}");
                }
            }

            foreach (Barrier barrier in maze.Barriers)
            {
                if (barrier.Cleared)
                {
                    continue;
                }
                if (Flat(barrier.Position - here) < GameConfig.InteractRange)
                {
                    pendingBarrier = barrier;
                    AskBarrierQuestion();
                    return;
                }
            }

            if (!keyHeld && maze.KeyObject != null
                && Flat(maze.KeyPosition - here) < GameConfig.InteractRange)
            {
                keyHeld = true;
                if (debug)
                {
                    Debug.Log("[cssim] key acquired");
                }
                Destroy(maze.KeyObject);
                hud.SetKey(true, false);
                hud.ShowBanner("ACCESS KEY ACQUIRED", UiKit.Warn, 2f);
                hud.SetHint("Head for the firewall.");
                return;
            }

            if (Flat(maze.FirewallPosition - here) < GameConfig.InteractRange + 0.8f)
            {
                if (keyHeld)
                {
                    levelsCleared++;
                    hud.ShowBanner("FIREWALL BREACHED", UiKit.Ok, 2f);
                    EnterLevel(level + 1);
                }
                else
                {
                    hud.SetHint("The firewall holds. Find the access key first.");
                }
            }
            else if (!keyHeld)
            {
                hud.SetHint("Find the access key.");
            }
        }

        private void UpdateBossFloor()
        {
            if (bossEngaged || boss == null)
            {
                return;
            }

            if (Flat(boss.BossPosition - player.transform.position) < 9f)
            {
                bossEngaged = true;
                hud.ShowBanner("SENTINEL ENGAGED", UiKit.Bad, 2f);
                AskBossQuestion();
            }
        }

        private static float Flat(Vector3 delta)
        {
            delta.y = 0f;
            return delta.magnitude;
        }

        // ------------------------------------------------------------------ questions

        private void OpenPanel(string context, Color accent, System.Action<bool> resolved)
        {
            ScenarioDto scenario = bank.Next(level);
            if (scenario == null)
            {
                hud.SetHint("No questions available for this level.");
                return;
            }

            if (debug)
            {
                Debug.Log("[cssim] ask " + scenario.id);
            }

            player.CanMove = false;
            player.LockPointer(false);
            panel.Ask(scenario, context, accent, resolved);
        }

        private void ResumeExploring()
        {
            if (debug)
            {
                Debug.Log("[cssim] resumed");
            }
            panel.Close();
            player.CanMove = true;
            player.LockPointer(true);
        }

        private void AskBarrierQuestion()
        {
            OpenPanel("FIREWALL BARRIER  /  LEVEL " + level, UiKit.Bad, correct =>
            {
                if (correct)
                {
                    Award();
                    pendingBarrier?.Clear();
                    pendingBarrier = null;
                    hud.ShowBanner("BARRIER CLEARED", UiKit.Ok, 1.4f);
                    ResumeExploring();
                    return;
                }

                if (!TakeDamage(GameConfig.WrongAnswerDamage))
                {
                    return;
                }

                // The barrier holds and a different question takes its place.
                hud.ShowBanner("-" + GameConfig.WrongAnswerDamage + " HP", UiKit.Bad, 1.2f);
                AskBarrierQuestion();
            });
        }

        private void AskBossQuestion()
        {
            OpenPanel("SENTINEL  /  " + GameConfig.PlayerDamage(levelsCleared) + " DAMAGE PER HIT",
                UiKit.Pink, correct =>
            {
                if (correct)
                {
                    Award();
                    int dealt = boss.TakeDamage(GameConfig.PlayerDamage(levelsCleared));
                    hud.ShowBanner("HIT  -" + dealt + " sentinel HP", UiKit.Ok, 1.2f);

                    if (boss.Defeated)
                    {
                        Victory();
                        return;
                    }
                }
                else
                {
                    if (!TakeDamage(GameConfig.WrongAnswerDamage))
                    {
                        return;
                    }
                    hud.ShowBanner("THE SENTINEL STRIKES  -" + GameConfig.WrongAnswerDamage + " HP",
                        UiKit.Bad, 1.4f);
                }

                AskBossQuestion();
            });
        }

        private void Award()
        {
            score += GameConfig.PointsPerCorrect;
            hud.SetScore(score);
            ReportState();
        }

        private void ReportState()
        {
            if (debug)
            {
                Debug.Log($"[cssim] state score={score} hp={Mathf.Max(hp, 0)} lives={lives} " +
                    $"level={level} bossHp={(boss != null ? boss.Hp : -1)}");
            }
        }

        /// <summary>Applies damage. Returns false when the hit ended the life, so callers stop.</summary>
        private bool TakeDamage(int amount)
        {
            hp -= amount;

            if (hp > 0)
            {
                hud.SetHealth(hp, lives);
                ReportState();
                return true;
            }

            hp = 0;
            lives--;
            hud.SetHealth(0, Mathf.Max(lives, 0));
            if (debug)
            {
                Debug.Log("[cssim] death lives=" + lives + " level=" + level);
            }

            if (lives > 0)
            {
                panel.Close();
                hud.ShowBanner("LIFE LOST  -  RESTARTING FLOOR", UiKit.Bad, 2.4f);
                if (boss != null)
                {
                    boss.Reset();
                }
                EnterLevel(level);
            }
            else
            {
                GameOver();
            }
            return false;
        }

        // ------------------------------------------------------------------ endings

        private void Victory()
        {
            running = false;
            panel.Close();
            player.CanMove = false;
            player.LockPointer(false);
            if (debug)
            {
                Debug.Log("[cssim] victory score=" + score);
            }
            hud.ShowEnd("FIREWALL SENTINEL DESTROYED", UiKit.Ok, score,
                "You cleared all " + GameConfig.MazeLevels + " maze floors and brought the sentinel down"
                + " with " + lives + " " + (lives == 1 ? "life" : "lives") + " to spare.",
                StartRun);
        }

        private void GameOver()
        {
            running = false;
            panel.Close();
            player.CanMove = false;
            player.LockPointer(false);
            TearDown();
            if (debug)
            {
                Debug.Log("[cssim] gameover score=" + score);
            }
            hud.ShowEnd("OUT OF LIVES", UiKit.Bad, score,
                "You fell on level " + level + ". The run restarts from the first floor.",
                StartRun);
        }
    }
}
