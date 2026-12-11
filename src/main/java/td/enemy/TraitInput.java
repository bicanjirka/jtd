package td.enemy;

/** What a {@link Trait} may read of its mob that takes work to gather. */
public enum TraitInput {
    /** {@link TraitContext#alliesNearby()} and {@link TraitContext#alliesOnBoard()}. */
    ALLIES,
    /** {@link TraitContext#effects()}. */
    EFFECTS,
    /** {@link TraitContext#farmed()}. */
    FARMED,
    /** {@link TraitContext#calledFallen()}. */
    CALLED,
    /** {@link TraitContext#onTrail()}. */
    TRAIL
}
