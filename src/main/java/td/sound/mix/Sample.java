package td.sound.mix;

/**
 * One take of a sound, decoded: 16-bit samples at {@link #FRAMES_PER_SECOND}. The array is handed over and never written
 * again, so a sample may be read on any thread. The one exception is a long one that is handed over while the rest of it is
 * still decoded: its later frames are silent until they are there, and whoever plays it is told of more by a new bank.
 *
 * @param frames   the samples of the first frame, one a channel, then those of the next
 * @param channels 1 or 2
 */
public record Sample(short[] frames, int channels) {

    /** The one rate everything is made, decoded and mixed at. */
    public static final int FRAMES_PER_SECOND = 44_100;
    static final float FULL_SCALE = 32_768f;

    public Sample {
        if (channels < 1 || channels > 2 || frames.length == 0 || frames.length % channels != 0) {
            throw new IllegalArgumentException(frames.length + " samples in " + channels + " channels");
        }
    }

    /** How many frames {@code seconds} last. */
    static int framesIn(double seconds) {
        return (int) Math.round(seconds * FRAMES_PER_SECOND);
    }

    /** How long it is, in frames. */
    public int length() {
        return this.frames.length / this.channels;
    }

    /** What it takes in memory. */
    public long bytes() {
        return (long) this.frames.length * Short.BYTES;
    }

    /** The frame {@code at} on the left, or the whole of a mono one, as a share of full scale. */
    float left(int at) {
        return this.frames[at * this.channels] / FULL_SCALE;
    }

    /** The frame {@code at} on the right, or the whole of a mono one, as a share of full scale. */
    float right(int at) {
        return this.frames[at * this.channels + this.channels - 1] / FULL_SCALE;
    }
}
