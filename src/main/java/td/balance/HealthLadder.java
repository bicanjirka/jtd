package td.balance;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoublePredicate;
import java.util.function.LongFunction;
import java.util.stream.LongStream;

/**
 * How much health a defence holds where tougher enemies do not always leak more: a round may leak at one health, hold at a
 * higher one, where what splits near the exit dies elsewhere, and leak again above it. A search for one edge lands in
 * whichever gap it meets first; the ladder tries every rung, a fixed ratio apart, and counts those that hold, so a gap costs
 * as much as it is wide. Where one health parts what holds from what leaks, it finds that health.
 *
 * @param first the first of the seeds
 * @param seeds how many seeds, from the first, each on rungs of its own
 */
record HealthLadder(long first, int seeds) {

    private static final double RUNG = 1.2;
    /** This many rungs in a row that hold, or that leak, leave none to try beyond them. */
    private static final int SETTLED = 4;
    private static final double LEAST = 1;
    private static final double MOST = 50_000_000;

    /**
     * The health each seed holds, in their order: 0 when nothing holds, infinite when no health within reason gets through.
     *
     * @param holdsAt for a seed, whether a health holds
     * @param guess   a health near which to start
     */
    List<Double> held(LongFunction<DoublePredicate> holdsAt, double guess) {
        // The rungs of the seeds lie evenly between one another, so the width of a rung averages out.
        return LongStream.range(0, this.seeds)
                .mapToObj(i -> heldBy(holdsAt.apply(this.first + i), guess * Math.pow(RUNG, (double) i / this.seeds))).toList();
    }

    private static double heldBy(DoublePredicate holds, double start) {
        List<Boolean> below = new ArrayList<>();
        double lowest = start;
        while (!endsWith(below, true)) {
            lowest /= RUNG;
            if (lowest < LEAST) {
                break;
            }
            below.add(holds.test(lowest));
        }
        List<Boolean> above = new ArrayList<>();
        for (double health = start; !endsWith(above, false); health *= RUNG) {
            if (health > MOST) {
                return Double.POSITIVE_INFINITY;
            }
            above.add(holds.test(health));
        }
        long held = below.stream().filter(rung -> rung).count() + above.stream().filter(rung -> rung).count();
        return held == 0 ? 0 : start * Math.pow(RUNG, held - below.size() - 0.5);
    }

    private static boolean endsWith(List<Boolean> rungs, boolean held) {
        return rungs.size() >= SETTLED && rungs.subList(rungs.size() - SETTLED, rungs.size()).stream().allMatch(rung -> rung == held);
    }
}
