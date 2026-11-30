package td.effect;

/** A yes/no a kind carries, read by the rules that ask for it. */
public enum EffectTag {
    /** Stops the enemy where it stands and keeps it from casting. */
    STOPS,
    /** Not renewed while it holds: one renewed before it ended would never end. */
    NOT_RENEWED,
    /** Its slow is a ceiling on speed against base, not a share of the speed it finds. */
    SPEED_CEILING,
    /** Its slow stretches the wind-up of a cast as well as the walk. */
    SLOWS_CASTS,
    /** A fire: a pool that reveals its carrier. */
    BURNING
}
