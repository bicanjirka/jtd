package td.tower;

import td.util.TickRate;

import java.util.OptionalInt;

/**
 * How long a tower keeps a moment it made (a blast, a bolt, a shatter, a reveal) for the presentation to tell of. How
 * long each moment is told is the presentation's choice, within this window; nothing in the game reads a kept moment.
 */
public final class MomentMemory {

    /** Long enough for the longest moment the presentation tells of. */
    public static final float SECONDS = 3f;
    public static final int TICKS = Math.round(TickRate.TICKS_PER_SECOND * SECONDS);

    private MomentMemory() {
    }

    /** The ticks from {@code madeAt} to {@code gameTime}, while they are within {@code window}; empty if it never was. */
    public static OptionalInt ticksSince(OptionalInt madeAt, int gameTime, int window) {
        if (madeAt.isEmpty()) {
            return OptionalInt.empty();
        }
        int ticks = gameTime - madeAt.getAsInt();
        return ticks >= 0 && ticks <= window ? OptionalInt.of(ticks) : OptionalInt.empty();
    }

    /** Whether a moment made at {@code madeAt} is past keeping at {@code now}. */
    public static boolean forgets(long madeAt, long now) {
        return now - madeAt >= TICKS;
    }

    /** Whether a moment made at {@code madeAtSeconds} on the wall clock is past keeping at {@code nowSeconds}. */
    public static boolean forgetsOnWallClock(double madeAtSeconds, double nowSeconds) {
        return nowSeconds - madeAtSeconds >= SECONDS;
    }
}
