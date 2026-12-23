package td.sound.mix;

import td.util.ThreadConfined;

/** Takes the high part out of what it is given: a filter of the second order, faded in and out so that it makes no step. */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class LowPass {

    private static final double CUTOFF_HERTZ = 500;

    // Butterworth's filter by the bilinear transform. StrictMath: Math's may differ in the last bit from one machine to the next.
    private static final double WARPED = StrictMath.tan(Math.PI * CUTOFF_HERTZ / Sample.FRAMES_PER_SECOND);
    private static final double DAMPED = WARPED * StrictMath.sqrt(2);
    private static final double SCALE = 1 + DAMPED + WARPED * WARPED;
    private static final double INPUT = WARPED * WARPED / SCALE;
    private static final double LAST_OUTPUT = 2 * (WARPED * WARPED - 1) / SCALE;
    private static final double OUTPUT_BEFORE = (1 - DAMPED + WARPED * WARPED) / SCALE;
    /** What is left of a sound below this is nothing: numbers much smaller would slow the machine. */
    private static final double NOTHING = 1e-20;

    private final GainRamp share = new GainRamp();
    private final Channel left = new Channel();
    private final Channel right = new Channel();
    private boolean used;

    /** What the filter keeps of one channel from frame to frame. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Channel {

        private double first;
        private double second;

        double next(double sample) {
            double filtered = INPUT * sample + this.first;
            this.first = 2 * INPUT * sample - LAST_OUTPUT * filtered + this.second;
            this.second = INPUT * sample - OUTPUT_BEFORE * filtered;
            return filtered;
        }

        void settle() {
            if (Math.abs(this.first) < NOTHING && Math.abs(this.second) < NOTHING) {
                this.clear();
            }
        }

        void clear() {
            this.first = 0;
            this.second = 0;
        }
    }

    /** Has {@code filtered} of what is heard be filtered within {@code frames}, from 0, nothing of it, to 1, all of it. */
    void moveTo(float filtered, int frames) {
        this.share.moveTo(filtered, frames);
        this.used = filtered > 0 || !this.share.isAtRest();
    }

    /** Filters the next frames of both channels in place. */
    void filter(float[] onLeft, float[] onRight) {
        if (!this.used) {
            this.left.clear();
            this.right.clear();
            return;
        }
        for (int i = 0; i < onLeft.length; i++) {
            float now = this.share.next();
            onLeft[i] += (float) (this.left.next(onLeft[i]) - onLeft[i]) * now;
            onRight[i] += (float) (this.right.next(onRight[i]) - onRight[i]) * now;
        }
        this.left.settle();
        this.right.settle();
    }
}
