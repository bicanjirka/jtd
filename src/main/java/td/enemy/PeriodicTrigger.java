package td.enemy;

/**
 * Fires every {@code intervalTicks} while alive, while its share of health is at least {@code minHealthFraction}
 * and at most {@code maxHealthFraction}; outside that it neither counts nor fires.
 *
 * @param minHealthFraction the share of health below which it stops counting and firing; {@code 0} for never
 * @param maxHealthFraction the share of health above which it waits; {@code 1} for never
 */
public record PeriodicTrigger(int intervalTicks, float minHealthFraction, float maxHealthFraction) implements AbilityTrigger {

    public PeriodicTrigger {
        if (minHealthFraction > maxHealthFraction) {
            throw new IllegalArgumentException("A periodic ability's health band is empty: " + minHealthFraction
                    + " to " + maxHealthFraction);
        }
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

    /** Whether it counts and fires at {@code healthFraction} of its mob's health. */
    boolean countsAt(float healthFraction) {
        return healthFraction >= this.minHealthFraction && healthFraction <= this.maxHealthFraction;
    }

    @Override
    public Occasion occasion() {
        return Occasion.RECURS;
    }

    @Override
    public int firstWaitTicks() {
        return this.intervalTicks;
    }
}
