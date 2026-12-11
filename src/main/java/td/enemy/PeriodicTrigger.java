package td.enemy;

/**
 * Fires every {@code intervalTicks} while alive, while its share of health is at least {@code minHealthFraction}
 * and at most {@code maxHealthFraction}, and while the phase its fight has reached is from {@code firstPhase} to
 * {@code lastPhase}; outside that it neither counts nor fires.
 *
 * @param minHealthFraction the share of health below which it stops counting and firing; {@code 0} for never
 * @param maxHealthFraction the share of health above which it waits; {@code 1} for never
 * @param firstPhase        the phase it waits for, the first being 0
 * @param lastPhase         the last phase it fires in; {@link #NO_LAST_PHASE} for every one that follows
 */
public record PeriodicTrigger(int intervalTicks, float minHealthFraction, float maxHealthFraction,
                              int firstPhase, int lastPhase)
        implements AbilityTrigger, PhaseBound {

    private static final int NO_LAST_PHASE = Integer.MAX_VALUE;

    public PeriodicTrigger {
        if (minHealthFraction > maxHealthFraction) {
            throw new IllegalArgumentException("A periodic ability's health band is empty: " + minHealthFraction
                    + " to " + maxHealthFraction);
        }
        if (firstPhase < 0 || firstPhase > lastPhase) {
            throw new IllegalArgumentException("A periodic ability fires in no phase: " + firstPhase + " to " + lastPhase);
        }
    }

    private PeriodicTrigger(int intervalTicks, float minHealthFraction, float maxHealthFraction) {
        this(intervalTicks, minHealthFraction, maxHealthFraction, 0, NO_LAST_PHASE);
    }

    public PeriodicTrigger(int intervalTicks) {
        this(intervalTicks, 0f, 1f);
    }

    /** Stops below {@code minHealthFraction} of its health. */
    public PeriodicTrigger(int intervalTicks, float minHealthFraction) {
        this(intervalTicks, minHealthFraction, 1f);
    }

    /** Waits until its health is at most {@code maxHealthFraction}, then fires every {@code intervalTicks}. */
    public static PeriodicTrigger whileBelow(int intervalTicks, float maxHealthFraction) {
        return new PeriodicTrigger(intervalTicks, 0f, maxHealthFraction);
    }

    /** Only in the phases {@code first} to {@code last} of its caster's fight, the fight's first being 0. */
    public PeriodicTrigger inPhases(int first, int last) {
        return new PeriodicTrigger(this.intervalTicks, this.minHealthFraction, this.maxHealthFraction, first, last);
    }

    /** Only once its caster's fight has reached phase {@code first}, the fight's first being 0. */
    public PeriodicTrigger fromPhase(int first) {
        return this.inPhases(first, NO_LAST_PHASE);
    }

    /** Whether it counts and fires in {@code phase}. */
    boolean runsIn(int phase) {
        return phase >= this.firstPhase && phase <= this.lastPhase;
    }

    @Override
    public int namedPhase() {
        return this.endsWithAPhase() ? this.lastPhase : this.firstPhase;
    }

    /** Whether a later phase ends it. */
    boolean endsWithAPhase() {
        return this.lastPhase != NO_LAST_PHASE;
    }
}
