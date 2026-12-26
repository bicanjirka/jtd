package td.sound.mix;

import td.util.ThreadConfined;

/** A gain, at rest or on its way to another, sample by sample: in a straight line, or gently at both ends. */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class GainRamp {

    private float from;
    private float target;
    private int length;
    private int done;
    private boolean gently;

    /** At rest at {@code gain}. */
    void set(float gain) {
        this.from = gain;
        this.target = gain;
        this.length = 0;
        this.done = 0;
    }

    /**
     * Sets out in a straight line for {@code gain}, to be there after {@code frames}. Where it is on its way there already
     * and will be there by then, it goes on as it does.
     */
    void moveTo(float gain, int frames) {
        if (gain == this.target && this.length - this.done <= frames) {
            return;
        }
        this.setOut(gain, frames, false);
    }

    /** Sets out for {@code gain}, to be there after {@code frames}: slowly at first, and slowly again as it comes there. */
    void easeTo(float gain, int frames) {
        this.setOut(gain, frames, true);
    }

    private void setOut(float gain, int frames, boolean gentle) {
        this.from = this.now();
        this.target = gain;
        this.length = frames;
        this.done = 0;
        this.gently = gentle;
    }

    /** The gain of this sample; the next call is the next sample's. */
    float next() {
        float gain = this.now();
        if (this.done < this.length) {
            this.done++;
        }
        return gain;
    }

    boolean isAtRest() {
        return this.done >= this.length;
    }

    private float now() {
        if (this.isAtRest()) {
            return this.target;
        }
        float way = (float) this.done / this.length;
        return this.from + (this.target - this.from) * (this.gently ? (float) (1 - Math.cos(Math.PI * way)) / 2 : way);
    }
}
