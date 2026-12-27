package td.sound.mix;

import td.util.ThreadConfined;

import java.util.Arrays;

/**
 * Sums the voices into blocks of 16-bit stereo, bus by bus, and rounds once at the end. It has a fixed number of voices
 * and makes nothing while it runs.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class SoundMixer {

    private static final int VOICES = 48;
    private static final int BYTES_A_FRAME = 2 * Short.BYTES;
    private static final SoundBus[] BUSES = SoundBus.values();

    private final Voice[] voices = new Voice[VOICES];
    private final GainRamp[] gains = new GainRamp[BUSES.length];
    private final LowPass lowPass = new LowPass();
    private final Farness musicFarness = new Farness();
    private final GainRamp master = new GainRamp();
    private final SoftClip clip = new SoftClip();
    private final float[] busLeft;
    private final float[] busRight;
    private final float[] left;
    private final float[] right;

    /** For blocks of {@code frames}, silent until its gains are set. */
    SoundMixer(int frames) {
        this.busLeft = new float[frames];
        this.busRight = new float[frames];
        this.left = new float[frames];
        this.right = new float[frames];
        Arrays.setAll(this.voices, _ -> new Voice());
        Arrays.setAll(this.gains, _ -> new GainRamp());
    }

    /**
     * Plays {@code sample} once, {@code rate} times as fast as it was made, from {@code across} the board.
     *
     * @return {@code false} where no voice is free, and nothing plays
     */
    boolean playOnce(Sample sample, SoundBus bus, float gain, double across, double rate) {
        int free = this.firstFree();
        if (free == VOICES) {
            return false;
        }
        this.voices[free].playOnce(sample, bus, gain, across, rate);
        return true;
    }

    /**
     * The same for {@code hold}, so that it can be let go before it is over. What {@code hold} had, if it fades, fades on
     * without it.
     *
     * @return {@code false} where no voice is free, or what {@code hold} has still sounds: nothing changes then
     */
    boolean playOnce(VoiceHold hold, Sample sample, SoundBus bus, float gain, double across, double rate) {
        int free = this.firstFree();
        if (free == VOICES || hold.state() == Voice.State.SOUNDS) {
            return false;
        }
        this.voices[free].playOnce(sample, bus, gain, across, rate);
        hold.take(this.voices[free]);
        return true;
    }

    /**
     * Plays {@code sample} on and on for {@code hold}, from its frame {@code from}: silent at first and at {@code gain}
     * after {@code fadeIn} frames. What {@code hold} had, if it fades, fades on without it.
     *
     * @return {@code false} where no voice is free, or what {@code hold} has still sounds: nothing changes then
     */
    boolean loop(VoiceHold hold, Sample sample, SoundBus bus, float gain, double across, int from, int fadeIn) {
        int free = this.firstFree();
        if (free == VOICES || hold.state() == Voice.State.SOUNDS) {
            return false;
        }
        this.voices[free].loop(sample, bus, gain, across, from, fadeIn);
        hold.take(this.voices[free]);
        return true;
    }

    /** Where the first free voice is; {@link #VOICES} where none is. */
    private int firstFree() {
        int at = 0;
        while (at < VOICES && this.voices[at].state() != Voice.State.OVER) {
            at++;
        }
        return at;
    }

    int freeVoices() {
        int free = 0;
        for (Voice voice : this.voices) {
            free += voice.state() == Voice.State.OVER ? 1 : 0;
        }
        return free;
    }

    /** Lets everything that plays once fade within {@code frames}, but for the music, whose player lets go of it. */
    void letGoOfOnce(int frames) {
        for (Voice voice : this.voices) {
            if (!voice.loops() && voice.bus() != SoundBus.MUSIC) {
                voice.letGo(frames);
            }
        }
    }

    /** Has {@code bus} be at {@code gain} within {@code frames}. */
    void setBus(SoundBus bus, float gain, int frames) {
        this.gains[bus.ordinal()].moveTo(gain, frames);
    }

    /** Has {@code share} of all but the player's own acts be dulled within {@code frames}, 0 being none of it and 1 all. */
    void setDullness(float share, int frames) {
        this.lowPass.moveTo(share, frames);
    }

    /** Has the music sound from {@code far} off within {@code frames}, 0 being as near as it is made and 1 as far as can be. */
    void setMusicFar(float far, int frames) {
        this.musicFarness.moveTo(far, frames);
    }

    /** Has the whole mix be at {@code gain} within {@code frames}. */
    void setMaster(float gain, int frames) {
        this.master.moveTo(gain, frames);
    }

    /** How many samples were too loud so far, and bent. */
    long bent() {
        return this.clip.bent();
    }

    /** The next block, little-endian, left before right. */
    void mix(byte[] block) {
        Arrays.fill(this.left, 0);
        Arrays.fill(this.right, 0);
        this.add(SoundBus.MUSIC);
        this.musicFarness.apply(this.left, this.right);
        this.add(SoundBus.AMBIENCE);
        this.add(SoundBus.EFFECTS);
        this.add(SoundBus.SIGNALS);
        this.lowPass.filter(this.left, this.right);
        this.add(SoundBus.OWN);
        for (int i = 0; i < this.left.length; i++) {
            float gain = this.master.next();
            put(block, i * BYTES_A_FRAME, this.clip.bend(this.left[i] * gain));
            put(block, i * BYTES_A_FRAME + Short.BYTES, this.clip.bend(this.right[i] * gain));
        }
    }

    private void add(SoundBus bus) {
        Arrays.fill(this.busLeft, 0);
        Arrays.fill(this.busRight, 0);
        for (Voice voice : this.voices) {
            if (voice.bus() == bus) {
                voice.addTo(this.busLeft, this.busRight);
            }
        }
        GainRamp gain = this.gains[bus.ordinal()];
        for (int i = 0; i < this.left.length; i++) {
            float now = gain.next();
            this.left[i] += this.busLeft[i] * now;
            this.right[i] += this.busRight[i] * now;
        }
    }

    private static void put(byte[] block, int at, float share) {
        int sample = Math.round(share * Sample.FULL_SCALE);
        block[at] = (byte) sample;
        block[at + 1] = (byte) (sample >> Byte.SIZE);
    }
}
