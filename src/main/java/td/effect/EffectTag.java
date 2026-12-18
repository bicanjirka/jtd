package td.effect;

/** A yes/no a kind carries, read by the rules that ask for it. */
public enum EffectTag {
    /** Stops the enemy where it stands and keeps it from casting. */
    STOPS,
    /** Keeps the enemy from casting, and nothing else. */
    STOPS_CASTS,
    /** Takes no stat from its carrier but speed. */
    ONLY_SLOWS,
    /** Not renewed while it holds: one renewed before it ended would never end. */
    NOT_RENEWED,
    /** Its slow is a ceiling on speed against base, not a share of the speed it finds. */
    SPEED_CEILING,
    /** Its slow stretches the wind-up of a cast as well as the walk. */
    SLOWS_CASTS,
    /** A fire: a pool that reveals its carrier. */
    BURNING,
    /** Every stack that reaches an enemy raises its tally of the kind, also one a full count has no room for. */
    TALLIED
}
