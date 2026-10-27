namespace Cssim.Sim
{
    /// <summary>
    /// A nudge for someone stuck on a question.
    ///
    /// <para>Hints are written per scenario <em>type</em> rather than per question, and
    /// deliberately so. A per-question hint drifts towards restating the answer, and the
    /// browser never receives the answer key — grading happens on the server, which is the
    /// one property of this project worth protecting above convenience.</para>
    ///
    /// <para>What these do instead is name the technique: where to look and what tells
    /// apart a real one from a fake. That is transferable to the next message someone gets
    /// in their own inbox, which a hint about this particular question would not be.</para>
    /// </summary>
    public static class Hints
    {
        /// <summary>The nudge for a scenario type, or a general one when the type is unknown.</summary>
        public static string ForType(string scenarioType)
        {
            switch (scenarioType)
            {
                case "PHISHING_EMAIL":
                    return "Read the sender's domain one character at a time — a digit standing in for a "
                        + "letter is the usual trick. Then ask what the message wants you to do in a hurry.";

                case "URL_INSPECTION":
                    return "Find the first single slash, then read the words immediately before it. That "
                        + "is the real domain. Everything to the left of it can be anything the attacker likes.";

                case "POLICY_DECISION":
                    return "Ask who benefits if you comply, and what you lose if the request turns out to "
                        + "be false. A safe answer is usually the one you can undo.";

                case "LOG_ANALYSIS":
                    return "Compare the lines against each other rather than reading each alone. Look for "
                        + "what changed: an unusual hour, a new address, a count that does not fit the rest.";

                default:
                    return "Slow down and name what feels wrong before you choose. The tell is usually a "
                        + "detail that does not match the rest of the message.";
            }
        }
    }
}
