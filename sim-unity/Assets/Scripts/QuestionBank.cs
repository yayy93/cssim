using System.Collections;
using System.Collections.Generic;
using UnityEngine;

namespace Cssim.Sim
{
    /// <summary>
    /// The question pools behind the run. Each level gets ten scenarios, drawn harder as the
    /// player climbs, and they cycle: a barrier that is failed comes back with a different
    /// question rather than the same one again.
    /// </summary>
    public class QuestionBank : MonoBehaviour
    {
        private readonly Dictionary<int, List<ScenarioDto>> pools = new Dictionary<int, List<ScenarioDto>>();
        private readonly Dictionary<int, int> cursors = new Dictionary<int, int>();

        public bool Ready { get; private set; }

        public string Error { get; private set; }

        public IEnumerator Load(ApiClient api)
        {
            ScenarioDto[] beginner = null;
            ScenarioDto[] intermediate = null;
            ScenarioDto[] advanced = null;

            yield return api.GetArray<ScenarioDto>("/api/scenarios?difficulty=BEGINNER", v => beginner = v);
            if (beginner == null)
            {
                Error = api.LastError ?? "Could not load questions.";
                yield break;
            }
            yield return api.GetArray<ScenarioDto>("/api/scenarios?difficulty=INTERMEDIATE", v => intermediate = v);
            yield return api.GetArray<ScenarioDto>("/api/scenarios?difficulty=ADVANCED", v => advanced = v);

            intermediate ??= new ScenarioDto[0];
            advanced ??= new ScenarioDto[0];

            // Level 1 is the beginner material, level 2 steps up, and level 3 leads with the
            // advanced labs and tops up from the intermediate ones. The boss floor mixes the
            // two hardest pools.
            pools[1] = Take(Shuffle(new List<ScenarioDto>(beginner)), GameConfig.QuestionsPerLevel);
            pools[2] = Take(Shuffle(new List<ScenarioDto>(intermediate)), GameConfig.QuestionsPerLevel);

            List<ScenarioDto> hardFirst = new List<ScenarioDto>(advanced);
            hardFirst.AddRange(Shuffle(new List<ScenarioDto>(intermediate)));
            pools[3] = Take(hardFirst, GameConfig.QuestionsPerLevel);

            List<ScenarioDto> bossPool = new List<ScenarioDto>(advanced);
            bossPool.AddRange(intermediate);
            pools[GameConfig.BossLevel] = Take(Shuffle(bossPool), GameConfig.QuestionsPerLevel);

            foreach (int level in new List<int>(pools.Keys))
            {
                if (pools[level].Count == 0)
                {
                    Error = "The server returned no questions for level " + level + ".";
                    yield break;
                }
                cursors[level] = 0;
            }

            Ready = true;
        }

        /// <summary>The next question for a level, wrapping round when the pool runs out.</summary>
        public ScenarioDto Next(int level)
        {
            if (!pools.TryGetValue(level, out List<ScenarioDto> pool) || pool.Count == 0)
            {
                return null;
            }

            int cursor = cursors[level];
            ScenarioDto scenario = pool[cursor % pool.Count];
            cursors[level] = (cursor + 1) % pool.Count;
            return scenario;
        }

        public int PoolSize(int level)
        {
            return pools.TryGetValue(level, out List<ScenarioDto> pool) ? pool.Count : 0;
        }

        private static List<ScenarioDto> Shuffle(List<ScenarioDto> items)
        {
            for (int i = items.Count - 1; i > 0; i--)
            {
                int j = Random.Range(0, i + 1);
                (items[i], items[j]) = (items[j], items[i]);
            }
            return items;
        }

        private static List<ScenarioDto> Take(List<ScenarioDto> items, int count)
        {
            if (items.Count <= count)
            {
                return items;
            }
            return items.GetRange(0, count);
        }
    }
}
