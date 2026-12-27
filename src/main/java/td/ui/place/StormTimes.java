package td.ui.place;

import td.ui.paint.Easing;
import td.ui.paint.Noise;
import td.ui.render.PlaceStage;

import java.util.OptionalInt;

/**
 * When lightning strikes in a storm between waves: at most once in each stretch of the clock, in more of them the longer
 * the storm has gathered. The flash is there at once, and the cloud glows after it as its thunder rolls.
 */
final class StormTimes {

    private static final double STRETCH = 4.5;
    private static final double EARLIEST = 0.3;
    private static final double LATEST = 1.5;
    /** The share of the stretches with a strike in them as the storm begins. */
    private static final double AT_FIRST = 0.5;
    /** The rounds a storm gathers before it strikes the board. */
    private static final int GATHERS = 2;
    private static final double FLASH = 0.8;
    private static final double ROLL_AFTER = 1.1;
    private static final double ROLL = 1.6;
    /** How long light takes to be whole, so that it is never there in one frame. */
    private static final double RISE = 0.04;
    private static final double ROLL_RISE = 0.12;

    private StormTimes() {
    }

    /** The stretch of the clock {@code seconds} lies in. */
    static int stretch(double seconds) {
        return (int) Math.floor(seconds / STRETCH);
    }

    /** Whether lightning strikes in {@code stretch} of a storm {@code grown} so far. */
    static boolean strikes(int stretch, double grown) {
        return Noise.of(stretch, 506) < AT_FIRST + (1 - AT_FIRST) * grown;
    }

    /** Which of the marks on the ground the strike of {@code stretch} hits; none while the storm only lights the sky. */
    static OptionalInt starStruck(int stretch, PlaceStage stage) {
        int stars = stage.marks().size();
        return stars == 0 || stage.past() < GATHERS ? OptionalInt.empty() : OptionalInt.of((int) (Noise.of(stretch, 500) * stars) % stars);
    }

    /** How far across the sky the strike of {@code stretch} is where it hits no mark, from 0 to 1. */
    static double acrossSky(int stretch) {
        return Noise.of(stretch, 501);
    }

    /** How long ago at {@code seconds} the strike of {@code stretch} began; negative before it. */
    static double since(int stretch, double seconds) {
        return seconds - stretch * STRETCH - EARLIEST - (LATEST - EARLIEST) * Noise.of(stretch, 505);
    }

    /** How bright the flash is {@code since} seconds after it began. */
    static double flash(double since) {
        return fading(since, RISE, FLASH);
    }

    /** How bright the cloud glows after it. */
    static double roll(double since) {
        return fading(since - ROLL_AFTER, ROLL_RISE, ROLL);
    }

    private static double fading(double since, double rise, double length) {
        double left = 1 - Easing.clamp01(since / length);
        return since < 0 ? 0 : left * left * Easing.clamp01(since / rise);
    }
}
