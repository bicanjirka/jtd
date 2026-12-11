package td.enemy;

import td.util.ThreadConfined;

import java.util.OptionalDouble;

/**
 * The standstill a boss's fight makes of the game once as a later phase begins, and perhaps as it ends: no tick runs while it lasts, so the boss
 * breaks out of the phase before in front of everyone. It runs on the wall clock, as long at every game speed, and only
 * where something {@link #advance}s it: a simulation with no one watching never stands still.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class PhaseTurn {

    /** Where in it the boss breaks into its new phase: it gathers itself up to here. */
    public static final float BREAK_SHARE = 0.5f;

    static final double SECONDS = 2.4;
    public static final double END_SECONDS = 3.6;

    private OptionalDouble since = OptionalDouble.empty();
    private double seconds = SECONDS;
    private float share = 1f;
    private volatile boolean on;
    private volatile boolean skipped;

    /** Holds the game still for {@code seconds}, or as long as a boss that turns at the same time does if that is longer. */
    void begin(double seconds) {
        this.seconds = this.on ? Math.max(this.seconds, seconds) : seconds;
        this.since = OptionalDouble.empty();
        this.share = 0f;
        this.skipped = false;
        this.on = true;
    }

    /** Takes it on to {@code nowSeconds}; the first time since it began is its start. */
    public void advance(double nowSeconds) {
        if (!this.on) {
            return;
        }
        double start = this.since.orElse(nowSeconds);
        this.since = OptionalDouble.of(start);
        this.share = (float) Math.min(1, (nowSeconds - start) / this.seconds);
        if (this.skipped || this.share >= 1f) {
            this.end();
        }
    }

    /** Ends it at once, as a level that is left does. */
    public void end() {
        this.share = 1f;
        this.on = false;
    }

    /** Any thread: asks for its end; whether there was one to end. */
    public boolean skip() {
        this.skipped = this.on;
        return this.on;
    }

    /** Any thread. */
    public boolean isOn() {
        return this.on;
    }

    /** How far it has got, 0 to 1; 1 while there is none. */
    public float share() {
        return this.share;
    }
}
