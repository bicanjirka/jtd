package td.balance;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoublePredicate;
import java.util.function.LongFunction;

/**
 * The search for the most health per enemy a defence holds: out from a guess by a fixed step until one health holds
 * and the next leaks, then the gap between them halved in ratio until it is within the tolerance. Each seed but the
 * first starts where the one before ended and steps out from there by little, since the seeds' edges lie close
 * together. Whether a health holds is a predicate, so the rule is the same whatever plays the wave.
 *
 * @param first     the first of the seeds
 * @param seeds     how many seeds, from the first, the edge is averaged over
 * @param tolerance how close in ratio the health that holds and the one that leaks end
 */
record CapacitySearch(long first, int seeds, double tolerance) {

    static final long FIRST_SEED = 1L;
    private static final int SEEDS = 5;
    private static final double TOLERANCE = 0.04;
    private static final int SCOUT_SEEDS = 2;
    private static final double SCOUT_TOLERANCE = 0.05;
    private static final double STEP = 1.5;
    private static final double STEP_FROM_A_SEED = 1.12;
    private static final double LEAST = 1;
    private static final double MOST = 50_000_000;

    CapacitySearch(int seeds, double tolerance) {
        this(FIRST_SEED, seeds, tolerance);
    }

    /** The one whose figures may be stored and set against each other. */
    static CapacitySearch standard() {
        return new CapacitySearch(SEEDS, TOLERANCE);
    }

    /** This search with few seeds and a wide tolerance, for ranking candidates of which only the best is measured in full. */
    CapacitySearch coarser() {
        return new CapacitySearch(this.first, Math.min(this.seeds, SCOUT_SEEDS), Math.max(this.tolerance, SCOUT_TOLERANCE));
    }

    /** This search on other seeds, for a second reading of what a first one picked as the best. */
    CapacitySearch from(long seed) {
        return new CapacitySearch(seed, this.seeds, this.tolerance);
    }

    /**
     * The edge averaged over the seeds: 0 when nothing holds, infinite when no health within reason gets through.
     *
     * @param holdsAt for a seed, whether a health holds
     * @param guess   a health to try first
     */
    double over(LongFunction<DoublePredicate> holdsAt, double guess) {
        return this.edges(holdsAt, guess).stream().mapToDouble(edge -> edge).sum() / this.seeds;
    }

    /** The edge of each seed, in their order. */
    List<Double> edges(LongFunction<DoublePredicate> holdsAt, double guess) {
        List<Double> edges = new ArrayList<>();
        double from = guess;
        double step = STEP;
        for (long seed = this.first; seed < this.first + this.seeds; seed++) {
            double edge = this.edge(holdsAt.apply(seed), from, step);
            if (edge > 0 && !Double.isInfinite(edge)) {
                from = edge;
                step = STEP_FROM_A_SEED;
            }
            edges.add(edge);
        }
        return List.copyOf(edges);
    }

    private double edge(DoublePredicate holds, double guess, double step) {
        double health = Math.max(LEAST, guess);
        double low;
        double high;
        if (holds.test(health)) {
            do {
                low = health;
                health *= step;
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
                health = Math.max(LEAST, health / step);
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
