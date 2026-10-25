namespace Cssim.Sim
{
    /// <summary>
    /// Every tunable number for the escape run, in one place.
    /// </summary>
    public static class GameConfig
    {
        public const int PlayerMaxHp = 100;
        public const int StartingLives = 3;
        public const int BossMaxHp = 350;

        /// <summary>Damage the player deals to the boss before any level has been cleared.</summary>
        public const int BaseDamage = 20;

        /// <summary>Added to the player's damage for every level cleared.</summary>
        public const int DamagePerLevel = 10;

        /// <summary>Cost of a wrong answer on the boss floor, where the stakes should be high.</summary>
        public const int WrongAnswerDamage = 20;

        /// <summary>Free skips per floor, for a question somebody simply cannot get.</summary>
        public const int SkipsPerFloor = 3;

        /// <summary>
        /// What a wrong answer costs on a maze floor.
        ///
        /// <para>Flat damage made the first floor as punishing as the last, which is the
        /// wrong way round: the first floor is where someone decides whether this is worth
        /// their time. Five wrong answers still end a life on level one, but it takes
        /// longer to get there.</para>
        /// </summary>
        public static int WrongAnswerDamageFor(int level)
        {
            if (level <= 1)
            {
                return 10;
            }
            return level == 2 ? 15 : 20;
        }

        public const int PointsPerCorrect = 100;

        /// <summary>Questions drawn into each level's pool; they cycle if the level needs more.</summary>
        public const int QuestionsPerLevel = 10;

        public const int MazeLevels = 3;

        /// <summary>The floor above the maze levels, where the boss waits.</summary>
        public const int BossLevel = MazeLevels + 1;

        public const float CellSize = 4.5f;
        public const float WallHeight = 3.2f;
        public const float InteractRange = 2.4f;

        /// <summary>
        /// Mazes grow with the level: 5x5, 7x7, then 9x9.
        ///
        /// <para>Each floor used to be two rings larger again. An eleven-square maze is a
        /// long walk to make twice, and most people met it already low on lives.</para>
        /// </summary>
        public static int MazeSize(int level)
        {
            return 5 + (level - 1) * 2;
        }

        /// <summary>
        /// Barriers standing between the player and the key or the firewall.
        ///
        /// <para>Three on the first floor rather than five. The first floor is teaching the
        /// controls and the loop; it does not also need to be the longest quiz.</para>
        /// </summary>
        public static int BarrierCount(int level)
        {
            if (level <= 1)
            {
                return 3;
            }
            return level == 2 ? 5 : 6;
        }

        /// <summary>Damage per correct answer once <paramref name="levelsCleared"/> floors are done.</summary>
        public static int PlayerDamage(int levelsCleared)
        {
            return BaseDamage + (levelsCleared * DamagePerLevel);
        }
    }
}
