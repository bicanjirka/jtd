package td.tower;

import td.stat.StatModifiers;

/** What a tower gives the towers around it, derived from where they stand and never stored. */
public interface BuffEmitter {
    /** A tower that gives nothing. */
    static BuffEmitter none() {
        return _ -> StatModifiers.none();
    }

    /** What this tower gives {@code other}, or {@link StatModifiers#none()}. */
    StatModifiers<TowerStat> buffFor(Tower other);

    /**
     * Whether {@link #buffFor} or {@link #xpBonusFor} can give anything, so a change to this
     * tower's own stats can change what others receive.
     */
    default boolean emitsBuffs() {
        return false;
    }

    /**
     * The share of a bounty this tower adds to the XP {@code earner} earns from it, derived from where
     * towers stand like a buff. Nothing by default, and nothing from a tower that does not {@link #emitsBuffs}.
     */
    default float xpBonusFor(Tower earner) {
        return 0f;
    }
}
