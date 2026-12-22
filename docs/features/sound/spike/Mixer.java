/**
 * Fixed blocks of 16-bit stereo from a fixed set of voices. Nothing is allocated after the constructor. Not thread-safe:
 * the trial calls it from one thread.
 */
final class Mixer {
    private static final float FULL = 32768f;

    /** One voice: a loop, or a sound that plays once. Its gain moves in a straight line, one step a frame. */
    private static final class Voice {
        private short[] samples;
        private int channels;
        private int frames;
        private boolean loop;
        private boolean alive;
        private boolean endsWithRamp;
        private int wait;
        private int at;
        private double place;
        private double rate;
        private float left;
        private float right;
        private float gain;
        private float target;
        private float step;
        private int ramp;
    }

    private final int block;
    private final Voice[] voices;
    private final float[] left;
    private final float[] right;
    private float master = 1;
    private boolean dull;
    private float b0;
    private float b1;
    private float a1;
    private float a2;
    private final float[] memory = new float[4];
    private long clipped;
    private float peak;

    Mixer(int block, int most) {
        this.block = block;
        left = new float[block];
        right = new float[block];
        voices = new Voice[most];
        for (int i = 0; i < most; i++) {
            voices[i] = new Voice();
        }
    }

    int loop(Wav wav, float gain) {
        int slot = take(wav, 0, gain, 0, 1);
        voices[slot].loop = true;
        return slot;
    }

    /** Plays once from `wait` frames into the next block, `pan` -1 to 1; a sound in the middle keeps its own level. */
    int once(Wav wav, int wait, float gain, float pan, double rate) {
        return take(wav, wait, gain, pan, rate);
    }

    void ramp(int slot, float target, int frames) {
        Voice voice = voices[slot];
        voice.target = target;
        voice.ramp = Math.max(1, frames);
        voice.step = (target - voice.gain) / voice.ramp;
    }

    void stop(int slot, int frames) {
        ramp(slot, 0, frames);
        voices[slot].endsWithRamp = true;
    }

    void master(float gain) {
        master = gain;
    }

    /** A low-pass of the second order on the whole mix, flat up to its corner. */
    void dull(double hz, double sampleRate) {
        double w = 2 * Math.PI * hz / sampleRate;
        double alpha = Math.sin(w) / Math.sqrt(2);
        double a0 = 1 + alpha;
        b0 = (float) ((1 - Math.cos(w)) / 2 / a0);
        b1 = 2 * b0;
        a1 = (float) (-2 * Math.cos(w) / a0);
        a2 = (float) ((1 - alpha) / a0);
        dull = true;
    }

    int alive() {
        int count = 0;
        for (Voice voice : voices) {
            count += voice.alive ? 1 : 0;
        }
        return count;
    }

    long clipped() {
        return clipped;
    }

    float peak() {
        return peak;
    }

    /** The next block as little-endian bytes, as an audio line takes them. */
    void mix(byte[] out) {
        java.util.Arrays.fill(left, 0);
        java.util.Arrays.fill(right, 0);
        for (Voice voice : voices) {
            if (voice.alive) {
                if (voice.loop) {
                    loop(voice);
                } else if (voice.rate == 1) {
                    straight(voice, voice.wait, block);
                } else {
                    bent(voice);
                }
                voice.wait = 0;
            }
        }
        if (dull) {
            filter(left, 0);
            filter(right, 2);
        }
        for (int i = 0, o = 0; i < block; i++, o += 4) {
            put(out, o, left[i] * master);
            put(out, o + 2, right[i] * master);
        }
    }

    private void put(byte[] out, int o, float value) {
        peak = Math.max(peak, Math.abs(value));
        int sample = (int) Math.floor(value * FULL + 0.5f);
        if (sample > 32767 || sample < -32768) {
            clipped++;
            sample = Math.clamp(sample, -32768, 32767);
        }
        out[o] = (byte) sample;
        out[o + 1] = (byte) (sample >> 8);
    }

    private int take(Wav wav, int wait, float gain, float pan, double rate) {
        for (int slot = 0; slot < voices.length; slot++) {
            Voice voice = voices[slot];
            if (!voice.alive) {
                double angle = (pan + 1) * Math.PI / 4;
                voice.samples = wav.samples();
                voice.channels = wav.channels();
                voice.frames = wav.frames();
                voice.loop = false;
                voice.alive = true;
                voice.endsWithRamp = false;
                voice.wait = wait;
                voice.at = 0;
                voice.place = 0;
                voice.rate = rate;
                voice.left = (float) (Math.sqrt(2) * Math.cos(angle) / FULL);
                voice.right = (float) (Math.sqrt(2) * Math.sin(angle) / FULL);
                voice.gain = gain;
                voice.ramp = 0;
                return slot;
            }
        }
        throw new IllegalStateException("no voice free");
    }

    private void loop(Voice voice) {
        for (int i = 0; i < block && voice.alive;) {
            int end = Math.min(block, i + voice.frames - voice.at);
            straight(voice, i, end);
            i = end;
            if (voice.at == voice.frames) {
                voice.at = 0;
                voice.alive = !(voice.endsWithRamp && voice.ramp == 0);
            }
        }
    }

    private void straight(Voice voice, int from, int to) {
        int end = Math.min(to, from + voice.frames - voice.at);
        int i = from;
        while (i < end) {
            // A stretch either moves the whole way or stands still, so the inner loops stay plain.
            int stretch = voice.ramp > 0 ? Math.min(end, i + voice.ramp) : end;
            float step = voice.ramp > 0 ? voice.step : 0;
            add(voice, i, stretch, step);
            voice.at += stretch - i;
            if (voice.ramp > 0) {
                advance(voice, stretch - i);
            }
            i = stretch;
            if (!voice.alive) {
                return;
            }
        }
        if (!voice.loop && voice.at == voice.frames) {
            voice.alive = false;
        }
    }

    private void add(Voice voice, int from, int to, float step) {
        short[] x = voice.samples;
        float gain = voice.gain;
        float l = voice.left;
        float r = voice.right;
        int at = voice.at - from;
        if (voice.channels == 2) {
            for (int i = from; i < to; i++) {
                float now = gain + step * (i - from);
                left[i] += x[2 * (at + i)] * now * l;
                right[i] += x[2 * (at + i) + 1] * now * r;
            }
        } else {
            for (int i = from; i < to; i++) {
                float value = x[at + i] * (gain + step * (i - from));
                left[i] += value * l;
                right[i] += value * r;
            }
        }
    }

    private void bent(Voice voice) {
        short[] x = voice.samples;
        int channels = voice.channels;
        int last = voice.frames - 1;
        double place = voice.place;
        for (int i = voice.wait; i < block; i++) {
            int at = (int) place;
            if (at >= last) {
                voice.alive = false;
                break;
            }
            float part = (float) (place - at);
            float now = voice.gain;
            float a = x[at * channels];
            float value = a + (x[(at + 1) * channels] - a) * part;
            left[i] += value * now * voice.left;
            if (channels == 2) {
                float b = x[at * 2 + 1];
                value = b + (x[at * 2 + 3] - b) * part;
            }
            right[i] += value * now * voice.right;
            place += voice.rate;
            if (voice.ramp > 0) {
                advance(voice, 1);
                if (!voice.alive) {
                    break;
                }
            }
        }
        voice.place = place;
    }

    private static void advance(Voice voice, int frames) {
        voice.gain += voice.step * frames;
        voice.ramp -= frames;
        if (voice.ramp == 0) {
            voice.gain = voice.target;
            voice.alive = !voice.endsWithRamp;
        }
    }

    private void filter(float[] x, int side) {
        float s1 = memory[side];
        float s2 = memory[side + 1];
        for (int i = 0; i < block; i++) {
            float in = x[i];
            float y = b0 * in + s1;
            s1 = b1 * in - a1 * y + s2;
            s2 = b0 * in - a2 * y;
            x[i] = y;
        }
        memory[side] = s1;
        memory[side + 1] = s2;
    }
}
