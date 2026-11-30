package td.enemy;

/** How a cast ended. */
public enum CastOutcome {
    /** It took effect. */
    RELEASED,
    /** A Freeze, a Daze, a Silence or an interrupting hit broke it, and it was lost. */
    BROKEN
}
