package td.effect;

/**
 * How applications of a kind combine: every kind is in exactly one of these. A kind's mode follows from how its source
 * applies it: what a tower keeps up by contact is in shares, what separate events build is a count each application
 * holds, what a source builds over time is a count that source holds, and what has no stacks is timed.
 */
public enum EffectStacking {
    /** One timer and no stacks; a reapplication keeps the stronger and the longer, and it ends at once. */
    TIMED,
    /**
     * One shared count on the enemy: applications add up to the cap, and while anything holds it (a pool, a field, an
     * aura, an application's own hold) it loses nothing; once nothing does, it loses one stack each fade step, the first
     * a whole step after the hold. The fade step is a length like any other: each application carries its own and each
     * tick a holder holds sets it, so tenacity reaches it only then.
     */
    COUNT,
    /**
     * One share per source, each on its own clock and worth its own stacks; the count is their sum up to the cap. A
     * recast from the same source refreshes its own share. A Bleed's shares are one per application instead: none renews
     * another, and they add up without a cap.
     */
    SHARES,
    /** A decaying fuel pool (burn, poison, Soulfire). */
    POOL,
    /** One dose whose damage halves as it runs: applications add their rates, and its time follows the rate. */
    DOSE
}
