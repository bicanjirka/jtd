package td.zone;

import td.util.TickRate;

/** The one rule of frost, whatever gives its pulses: they Chill, strike a frozen enemy harder, and may add up to a Freeze. */
public final class Frost {

    public static final float CHILL = 0.4f;
    public static final float CHILL_SECONDS = 2f;
    public static final float FROZEN_TIMES = 2f;
    /** What frost that freezes counts its pulses toward. */
    public static final ZonePulse.Freeze FREEZE = new ZonePulse.Freeze(4, Math.round(TickRate.TICKS_PER_SECOND));

    private static final ZonePulse.Slow SLOW = new ZonePulse.Slow(CHILL, Math.round(CHILL_SECONDS * TickRate.TICKS_PER_SECOND));

    private Frost() {
    }

    /** A pulse of frost of {@code strength} that counts toward no Freeze. */
    public static ZonePulse pulse(int strength) {
        return ZonePulse.of(strength).withSlow(SLOW).withFrozenTimes(FROZEN_TIMES);
    }
}
