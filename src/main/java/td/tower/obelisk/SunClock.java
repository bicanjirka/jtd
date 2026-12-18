package td.tower.obelisk;

import td.path.Bearing;
import td.util.TickRate;

/**
 * The one sun every stone keeps time by: a day is one full turn of the Sundial's shadow, and noon starts it. Where the
 * shadow points is worked out from the wave's tick alone, so every stone's shadow points the same way, and one that
 * stood frozen is back in step the tick it thaws. The shadow turns counterclockwise on screen, so its angle falls.
 */
public final class SunClock {

    /** How long a day lasts. */
    public static final int DAY_TICKS = Math.round(5 * TickRate.TICKS_PER_SECOND);

    private static final double TWO_PI = Math.PI * 2;
    private static final double RADIANS_PER_TICK = TWO_PI / DAY_TICKS;
    /** At noon the shadow falls where the board's light, from the top left, casts every shadow. */
    private static final double NOON_RADIANS = Math.PI / 4;

    private SunClock() {
    }

    /** Which day of the wave {@code tickOfWave} falls in, the first being 0. */
    public static int dayOf(int tickOfWave) {
        return Math.floorDiv(tickOfWave, DAY_TICKS);
    }

    /** Whether {@code tickOfWave} is noon: the tick a day begins on. */
    public static boolean isNoon(int tickOfWave) {
        return Math.floorMod(tickOfWave, DAY_TICKS) == 0;
    }

    /** The shadow's heading {@code tickOfWave} ticks into the wave; a fraction of a tick turns it part of a step. */
    public static double radiansAt(double tickOfWave) {
        double intoDay = tickOfWave - Math.floor(tickOfWave / DAY_TICKS) * DAY_TICKS;
        return Bearing.normalized(NOON_RADIANS - intoDay * RADIANS_PER_TICK);
    }

    /**
     * The heading the shadow's step that ends {@code tickOfWave} ticks into the wave starts from: what
     * {@link #sweptFrom} asks, worked out once for every bearing of the tick.
     */
    static double stepStart(int tickOfWave) {
        return radiansAt(tickOfWave - 1);
    }

    /**
     * Whether the shadow crossed {@code bearing} in the step that starts at {@code stepStart}. Half-open, so a still
     * bearing is crossed exactly once a day.
     */
    static boolean sweptFrom(double stepStart, double bearing) {
        double behind = (stepStart - bearing) % TWO_PI;
        return (behind < 0 ? behind + TWO_PI : behind) < RADIANS_PER_TICK;
    }
}
