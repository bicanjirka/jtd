package td.enemy;

import td.effect.EffectKind;

/**
 * An enemy as the one that keeps count of what it has taken toward a kind of effect: what towers that must agree on a
 * count read and raise, since a tower remembers nothing about whom it touched.
 */
public interface TallyKeeper {

    /** How many it has taken toward {@code kind}: the stacks of a tallied kind, the pulses of frost toward a Freeze. */
    int tally(EffectKind kind);

    /** Raises its count toward {@code kind} by {@code by}; the count it reached. */
    int raiseTally(EffectKind kind, int by);
}
