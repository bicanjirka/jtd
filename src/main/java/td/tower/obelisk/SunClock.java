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

    /** How many ticks into its day {@code tickOfWave} is: none on the tick the day begins. */
    public static int ticksIntoDay(int tickOfWave) {
        return Math.floorMod(tickOfWave, DAY_TICKS);
    }

    /** Whether {@code tickOfWave} is noon: the tick a day begins on. */
    public static boolean isNoon(int tickOfWave) {
        return ticksIntoDay(tickOfWave) == 0;
    }

    /**
     * The shadow's heading {@code tickOfWave} ticks into the wave, on a day it runs {@code backward} or not; a fraction
     * of a tick turns it part of a step. A day that runs backward turns the other way from the same noon to the next, so
     * the shadow never jumps.
     */
    public static double radiansAt(double tickOfWave, boolean backward) {
        double intoDay = tickOfWave - Math.floor(tickOfWave / DAY_TICKS) * DAY_TICKS;
        return Bearing.normalized(NOON_RADIANS + (backward ? intoDay : -intoDay) * RADIANS_PER_TICK);
    }

    /** Which step of its day the shadow takes in the tick that ends {@code tickOfWave} ticks into the wave, from 0. */
    static int stepOfDay(int tickOfWave) {
        return ticksIntoDay(tickOfWave - 1);
    }

    /**
     * Which step of a day the shadow crosses {@code bearing} in, turning {@code backward} or not: worked out from the
     * bearing alone, so each bearing falls in exactly one step a day, however the steps' edges round.
     */
    static int stepCrossing(double bearing, boolean backward) {
        double turned = backward ? bearing - NOON_RADIANS : NOON_RADIANS - bearing;
        return Math.floorMod((int) Math.floor(turned / RADIANS_PER_TICK), DAY_TICKS);
    }
}
