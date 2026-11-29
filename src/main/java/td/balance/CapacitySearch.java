package td.balance;

import java.util.function.DoublePredicate;
import java.util.function.LongFunction;

/**
 * The search for the most health per enemy a defence holds: out from a guess by a fixed step until one health holds
 * and the next leaks, then the gap between them halved in ratio until it is within the tolerance. Whether a health
 * holds is a predicate, so the rule is the same whatever plays the wave.
 *
 * @param seeds     how many seeds, from the first, the edge is averaged over
 * @param tolerance how close in ratio the health that holds and the one that leaks end
 */
record CapacitySearch(int seeds, double tolerance) {

    static final long FIRST_SEED = 1L;
    private static final int SEEDS = 5;
    private static final double TOLERANCE = 0.02;
    private static final int QUICK_SEEDS = 1;
    private static final double QUICK_TOLERANCE = 0.1;
    private static final int SCOUT_SEEDS = 2;
    private static final double SCOUT_TOLERANCE = 0.05;
    private static final double STEP = 1.5;
    private static final double LEAST = 1;
    private static final double MOST = 50_000_000;

    /** A full run's search. */
    static CapacitySearch full() {
        return new CapacitySearch(SEEDS, TOLERANCE);
    }

    /** One seed and a coarse search, for a look at the numbers that is stored nowhere. */
    static CapacitySearch quick() {
        return new CapacitySearch(QUICK_SEEDS, QUICK_TOLERANCE);
    }

    /** This search with few seeds and a wide tolerance, for ranking candidates of which only the best is measured in full. */
    CapacitySearch coarser() {
        return new CapacitySearch(Math.min(this.seeds, SCOUT_SEEDS), Math.max(this.tolerance, SCOUT_TOLERANCE));
    }

    /**
     * The edge averaged over the seeds: 0 when nothing holds, infinite when no health within reason gets through.
     *
     * @param holdsAt for a seed, whether a health holds
     * @param guess   a health to try first
     */
    double over(LongFunction<DoublePredicate> holdsAt, double guess) {
        double sum = 0;
        for (long seed = FIRST_SEED; seed < FIRST_SEED + this.seeds; seed++) {
            sum += this.edge(holdsAt.apply(seed), guess);
        }
        return sum / this.seeds;
    }

    /** Where {@code holds} stops holding, searched from {@code guess}. */
    double edge(DoublePredicate holds, double guess) {
        double health = Math.max(LEAST, guess);
        double low;
        double high;
        if (holds.test(health)) {
            do {
                low = health;
                health *= STEP;
                if (health > MOST) {
                    return Double.POSITIVE_INFINITY;
                }
            } while (holds.test(health));
            high = health;
        } else {
            do {
                high = health;
                if (health <= LEAST) {
                    return 0;
                }
                health = Math.max(LEAST, health / STEP);
            } while (!holds.test(health));
            low = health;
        }
        while (high > low * (1 + this.tolerance) && high - low > LEAST) {
            double middle = Math.sqrt(low * high);
            if (holds.test(middle)) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return Math.sqrt(low * high);
    }
}
