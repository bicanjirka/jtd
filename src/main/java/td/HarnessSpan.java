package td;

/**
 * How long a run of the harness plays. Counted in whole plays and not in ticks: rounds that last a little longer would
 * otherwise cost a pass one of its few plays, and every figure would move by what the machine had yet to warm up to.
 */
enum HarnessSpan {

    LAST_ROUNDS(2, 7),
    FIGHT(2, 4),
    WHOLE_LEVEL(1, 1);

    /** A play that has not ended by itself by then is cut off. */
    static final int TICKS_PER_PLAY = 20_000;
    private static final int BRIEF_PASSES = 3;
    private static final int FULL_PASSES = 5;

    private final int briefPlays;
    private final int fullPlays;

    HarnessSpan(int briefPlays, int fullPlays) {
        this.briefPlays = briefPlays;
        this.fullPlays = fullPlays;
    }

    /** The passes measured, after one that only warms up. */
    static int passes(boolean full) {
        return full ? FULL_PASSES : BRIEF_PASSES;
    }

    int playsPerPass(boolean full) {
        return full ? this.fullPlays : this.briefPlays;
    }

    /** Before the first pass, which would else measure the compiler and the pictures painted for the first time. */
    int warmUpPlays() {
        return this.briefPlays;
    }
}
