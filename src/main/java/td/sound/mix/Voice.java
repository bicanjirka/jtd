package td.sound.mix;

import td.util.ThreadConfined;

/**
 * One sample as it is heard: once or on and on, at a gain, a place and a pitch. It is used again for another once it is
 * over, and counts its uses, so that whoever holds one can tell.
 */
@ThreadConfined(value = ThreadConfined.Owner.SOUND)
final class Voice {

    /** Where a sound without a place is, and one in the middle of the board. */
    static final double MIDDLE = 0.5;
    /** How far to a side the edges of the board are heard, 1 being that side alone. */
    private static final double WIDEST = 0.5;
    /** What a change of place takes, so that it makes no step. */
    private static final int PAN_FRAMES = Sample.framesIn(0.01);
    private static final Sample SILENCE = new Sample(new short[]{0}, 1);

    /** What a voice does. */
    enum State {
        OVER,
        SOUNDS,
        /** It sounds and is on its way to silence, where it is over. */
        FADES
    }

    private final GainRamp gain = new GainRamp();
    private final GainRamp left = new GainRamp();
    private final GainRamp right = new GainRamp();

    private Sample sample = SILENCE;
    private SoundBus bus = SoundBus.EFFECTS;
    private State state = State.OVER;
    private boolean loops;
    private int uses;
    /** Where in the sample the next frame is heard; between two of its frames where the pitch is not its own. */
    private double place;
    /** How far it goes on at each frame: less than nothing where a loop runs backward. */
    private double rate;

    /** Plays {@code heard} once, {@code faster} times as fast as it was made, from {@code across} the board. */
    void playOnce(Sample heard, SoundBus on, float loud, double across, double faster) {
        this.begin(heard, on, across);
        this.loops = false;
        this.place = 0;
        this.rate = faster;
        this.gain.set(loud);
    }

    /** Plays {@code heard} on and on from its frame {@code from}, silent at first and at {@code loud} after {@code fadeIn} frames. */
    void loop(Sample heard, SoundBus on, float loud, double across, int from, int fadeIn) {
        this.begin(heard, on, across);
        this.loops = true;
        this.place = from % heard.length();
        this.rate = 1;
        this.gain.set(0);
        this.gain.moveTo(loud, fadeIn);
    }

    private void begin(Sample heard, SoundBus on, double across) {
        this.uses++;
        this.sample = heard;
        this.bus = on;
        this.state = State.SOUNDS;
        this.left.set(this.leftAt(across));
        this.right.set(this.rightAt(across));
    }

    /** Has it be at {@code loud} within {@code frames}; one that fades sounds again. */
    void moveTo(float loud, int frames) {
        if (this.state != State.OVER) {
            this.state = State.SOUNDS;
            this.gain.moveTo(loud, frames);
        }
    }

    /** Lets it fade, to be over within {@code frames}; one that fades already goes on as it does. */
    void letGo(int frames) {
        if (this.state == State.SOUNDS) {
            this.state = State.FADES;
            this.gain.moveTo(0, frames);
        }
    }

    /** The same, but it goes slowly at first and slowly as it ends, as music leaves. */
    void fadeAway(int frames) {
        if (this.state == State.SOUNDS) {
            this.state = State.FADES;
            this.gain.easeTo(0, frames);
        }
    }

    /** Has it run the other way through its sample from where it is. */
    void turnAbout() {
        this.rate = -this.rate;
    }

    /** Has it be heard from {@code across} the board. */
    void placeAt(double across) {
        this.left.moveTo(this.leftAt(across), PAN_FRAMES);
        this.right.moveTo(this.rightAt(across), PAN_FRAMES);
    }

    State state() {
        return this.state;
    }

    /** How many sounds it has been given so far. */
    int uses() {
        return this.uses;
    }

    SoundBus bus() {
        return this.bus;
    }

    boolean loops() {
        return this.loops;
    }

    /** Adds its next frames to {@code toLeft} and {@code toRight}. */
    void addTo(float[] toLeft, float[] toRight) {
        for (int i = 0; i < toLeft.length && this.state != State.OVER; i++) {
            int at = (int) this.place;
            float part = (float) (this.place - at);
            float now = this.gain.next();
            float onLeft = this.sample.left(at);
            float onRight = this.sample.right(at);
            if (part > 0) {
                int next = this.after(at);
                onLeft += (this.sample.left(next) - onLeft) * part;
                onRight += (this.sample.right(next) - onRight) * part;
            }
            toLeft[i] += onLeft * now * this.left.next();
            toRight[i] += onRight * now * this.right.next();
            this.advance();
        }
    }

    /** The frame that follows {@code at}; the last of what plays once is held. */
    private int after(int at) {
        int next = at + 1;
        if (next < this.sample.length()) {
            return next;
        }
        return this.loops ? 0 : at;
    }

    private void advance() {
        this.place += this.rate;
        if (this.place < 0) {
            this.place += this.sample.length();
        }
        if (this.place >= this.sample.length()) {
            if (this.loops) {
                this.place -= this.sample.length();
            } else {
                this.end();
            }
        }
        if (this.state == State.FADES && this.gain.isAtRest()) {
            this.end();
        }
    }

    /** Over, and it holds the sample no longer. */
    private void end() {
        this.state = State.OVER;
        this.sample = SILENCE;
    }

    /** Equal power: as loud in all wherever it is, and in the middle as it was made. A stereo sample has its places in it. */
    private float leftAt(double across) {
        return this.sample.channels() == 1 ? (float) Math.sqrt(1 - sideOf(across)) : 1;
    }

    private float rightAt(double across) {
        return this.sample.channels() == 1 ? (float) Math.sqrt(1 + sideOf(across)) : 1;
    }

    private static double sideOf(double across) {
        return (across - MIDDLE) * 2 * WIDEST;
    }
}
