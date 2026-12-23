package td.ui.sheet;

import td.ui.render.IconFace;
import td.util.TickRate;

/** A face with the time what it stands for has left. Pure. */
final class TimedFaceText {

    private static final int COUNTED_BELOW_TICKS = Math.round(10 * TickRate.TICKS_PER_SECOND);
    /** The longest count that leaves the seconds room beside it. */
    private static final int COUNT_LENGTH_BESIDE_TIME = 1;

    private TimedFaceText() {
    }

    /** {@code face}, its count set, with {@code clock} swept as far as it ran, and its last seconds counted. */
    static IconFace of(IconFace face, int remaining, int clock) {
        IconFace swept = clock > 0 ? face.withElapsed(1f - (float) remaining / clock) : face;
        return remaining < COUNTED_BELOW_TICKS && face.corner().length() <= COUNT_LENGTH_BESIDE_TIME
                ? swept.withSeconds((int) Math.ceil(remaining / (double) TickRate.TICKS_PER_SECOND) + "s") : swept;
    }
}
