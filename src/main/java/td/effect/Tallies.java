package td.effect;

import td.util.ThreadConfined;

/**
 * The counts one enemy keeps of what it has taken, one per {@link EffectKind}: the stacks of a kind tagged
 * {@link EffectTag#TALLIED} that reached it, and whatever else a tower counts toward a kind (the pulses of frost toward
 * a Freeze). A count only rises, for as long as the enemy lives, so whoever reads it acts on the multiples it passes:
 * a count that started over would lose what one source gave as soon as another counted.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class Tallies {

    private final int[] counts = new int[EffectKind.values().length];

    /** How many it has taken toward {@code kind}. */
    public int count(EffectKind kind) {
        return this.counts[kind.ordinal()];
    }

    /** Raises its count toward {@code kind} by {@code by}; the count it reached. */
    public int raise(EffectKind kind, int by) {
        this.counts[kind.ordinal()] += by;
        return this.counts[kind.ordinal()];
    }

    /** {@code stacks} of {@code kind} reached the enemy, whether or not there was room for them. */
    void arrived(EffectKind kind, int stacks) {
        if (kind.rule().tags().contains(EffectTag.TALLIED)) {
            this.raise(kind, stacks);
        }
    }
}
