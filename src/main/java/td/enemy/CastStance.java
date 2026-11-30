package td.enemy;

/** How an enemy stands while it winds up a cast. */
public enum CastStance {
    /** It keeps walking. */
    WALKING,
    /** It stands where it is until the cast is released or broken: the spell needs it to focus. */
    FOCUSED
}
