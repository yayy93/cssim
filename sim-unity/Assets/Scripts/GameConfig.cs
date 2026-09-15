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

        /// <summary>Cost of a wrong answer at a maze barrier, and of one the boss punishes.</summary>
        public const int WrongAnswerDamage = 20;

        public const int PointsPerCorrect = 100;

        /// <summary>Questions drawn into each level's pool; they cycle if the level needs more.</summary>
        public const int QuestionsPerLevel = 10;

        public const int MazeLevels = 3;

        /// <summary>The floor above the maze levels, where the boss waits.</summary>
        public const int BossLevel = MazeLevels + 1;

        public const float CellSize = 4.5f;
        public const float WallHeight = 3.2f;
        public const float InteractRange = 2.4f;

        /// <summary>Mazes grow with the level: 7x7, 9x9, then 11x11.</summary>
        public static int MazeSize(int level)
        {
            return 7 + (level - 1) * 2;
        }

        /// <summary>Barriers standing between the player and the key or the firewall.</summary>
        public static int BarrierCount(int level)
        {
            return 4 + level;
        }

        /// <summary>Damage per correct answer once <paramref name="levelsCleared"/> floors are done.</summary>
        public static int PlayerDamage(int levelsCleared)
        {
            return BaseDamage + (levelsCleared * DamagePerLevel);
        }
    }
}
