package td.sound.mix;

import td.util.ThreadConfined;

import java.util.Arrays;

/**
 * Has what it is given sound from far off, as through deep water: what is high goes first and comes back last, all of it
 * draws together in the middle, and its echo is heard more than itself.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class Farness {

    /** Over this it lets nothing through: near, which is all that can be heard, and as far off as can be. */
    private static final double NEAR_HERTZ = 16000;
    private static final double FAR_HERTZ = 620;
    /** Under the square root of 2, so that it swells a little where it cuts. */
    private static final double DAMPING = 1;
    /** How far the cut sways while it is far off, as a share of itself, and how often a second. */
    private static final double SWAY = 0.22;
    private static final double SWAYS_A_SECOND = 0.19;
    private static final float FAR_GAIN = CueRule.gain(-7);
    /** What is left of the difference between the left and the right. */
    private static final float FAR_WIDTH = 0.35f;
    private static final float FAR_ECHO = 0.4f;
    /** How much of an echo is echoed again, on the other side. */
    private static final float ECHOED_AGAIN = 0.55f;
    /** How far off it is once nothing is heard of it as it was given, so that the filter comes in without a step. */
    private static final float ALL_FILTERED = 0.12f;
    /** What is left of a sound below this is nothing: numbers much smaller would slow the machine. */
    private static final double NOTHING = 1e-15;

    private final GainRamp share = new GainRamp();
    private final Channel left = new Channel(Sample.framesIn(0.113));
    private final Channel right = new Channel(Sample.framesIn(0.167));
    private boolean used;
    /** How far off it was as the last block ended. */
    private float far;
    /** Where the filter cut as the last block ended, as it is reckoned with. */
    private double cut = cutAt(NEAR_HERTZ);
    private long frame;

    /** What is kept of one channel from frame to frame. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Channel {

        private final float[] echo;
        private int at;
        private double first;
        private double second;

        Channel(int echoFrames) {
            this.echo = new float[echoFrames];
        }

        /** By a filter of the second order whose cut may move at every frame and makes no sound by that. */
        float filtered(float sample, double cut) {
            double band = (this.first + cut * (sample - this.second)) / (1 + cut * (cut + DAMPING));
            double low = this.second + cut * band;
            this.first = 2 * band - this.first;
            this.second = 2 * low - this.second;
            return (float) low;
        }

        float echoed() {
            return this.echo[this.at];
        }

        /** What is heard again once its echo has come round. */
        void keep(float sample) {
            this.echo[this.at] = Math.abs(sample) < NOTHING ? 0 : sample;
            this.at = (this.at + 1) % this.echo.length;
        }

        void settle() {
            this.first = Math.abs(this.first) < NOTHING ? 0 : this.first;
            this.second = Math.abs(this.second) < NOTHING ? 0 : this.second;
        }

        void clear() {
            this.first = 0;
            this.second = 0;
            Arrays.fill(this.echo, 0);
        }
    }

    /** Has it be {@code next} within {@code frames}, from 0, as near as it was made, to 1. */
    void moveTo(float next, int frames) {
        this.share.moveTo(next, frames);
        boolean wasUsed = this.used;
        this.used = next > 0 || !this.share.isAtRest();
        if (wasUsed && !this.used) {
            this.left.clear();
            this.right.clear();
            this.far = 0;
            this.cut = cutAt(NEAR_HERTZ);
        }
    }

    /** Has the next frames of both channels sound so, in place. */
    void apply(float[] onLeft, float[] onRight) {
        if (!this.used) {
            return;
        }
        double from = this.cut;
        double step = (this.nextCut() - from) / onLeft.length;
        for (int i = 0; i < onLeft.length; i++) {
            this.far = this.share.next();
            double now = from + step * i;
            float ofLeft = this.left.filtered(onLeft[i], now);
            float ofRight = this.right.filtered(onRight[i], now);
            float echoOfLeft = this.left.echoed();
            float echoOfRight = this.right.echoed();
            this.left.keep(ofLeft + echoOfRight * ECHOED_AGAIN);
            this.right.keep(ofRight + echoOfLeft * ECHOED_AGAIN);
            float gain = this.drawnTo(FAR_GAIN);
            float again = FAR_ECHO * this.far;
            float heardLeft = ofLeft * gain + echoOfLeft * again;
            float heardRight = ofRight * gain + echoOfRight * again;
            float middle = (heardLeft + heardRight) / 2;
            float side = (heardLeft - heardRight) / 2 * this.drawnTo(FAR_WIDTH);
            float filtered = Math.min(1, this.far / ALL_FILTERED);
            onLeft[i] += (middle + side - onLeft[i]) * filtered;
            onRight[i] += (middle - side - onRight[i]) * filtered;
        }
        this.cut = from + step * onLeft.length;
        this.frame += onLeft.length;
        this.left.settle();
        this.right.settle();
    }

    /** From 1 where it is near to {@code whenFar} where it is as far off as can be. */
    private float drawnTo(float whenFar) {
        return 1 + (whenFar - 1) * this.far;
    }

    /** A step of the way there is as many tones wherever it is taken. */
    private double nextCut() {
        double sways = SWAYS_A_SECOND * this.frame / Sample.FRAMES_PER_SECOND;
        double sway = 1 + SWAY * this.far * StrictMath.sin(2 * Math.PI * sways);
        return cutAt(NEAR_HERTZ * StrictMath.pow(FAR_HERTZ / NEAR_HERTZ, this.far) * sway);
    }

    // StrictMath: Math's may differ in the last bit from one machine to the next.
    private static double cutAt(double hertz) {
        return StrictMath.tan(Math.PI * hertz / Sample.FRAMES_PER_SECOND);
    }
}
