package td.sound.mix;

import td.util.ThreadConfined;

/**
 * Bends what is too loud under a ceiling below full scale, and leaves the rest as it is. It has no memory, so it adds no
 * delay, and the curve leaves the straight line without a step or a corner. How much it bent is counted: a mix that leans
 * on it is too loud.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class SoftClip {

    /** From here on the curve bends, so that what is not too loud is left alone. */
    private static final float THRESHOLD = 0.708f;
    /** What it never passes. */
    private static final float CEILING = 0.891f;
    private static final float ROOM = CEILING - THRESHOLD;

    private long bent;

    float bend(float sample) {
        float size = Math.abs(sample);
        if (size <= THRESHOLD) {
            return sample;
        }
        this.bent++;
        // StrictMath: Math's may differ in the last bit from one machine to the next.
        return Math.copySign(THRESHOLD + ROOM * (float) StrictMath.tanh((size - THRESHOLD) / ROOM), sample);
    }

    /** How many samples it has bent so far. */
    long bent() {
        return this.bent;
    }
}
