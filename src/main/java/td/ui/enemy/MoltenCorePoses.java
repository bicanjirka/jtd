package td.ui.enemy;

/**
 * Which of its bodies the Molten Core wears: how far its flames lean back, in steps, as its hurt drives it faster. Its
 * frame builder sends the number, its being reads it back.
 */
record MoltenCorePoses(int lean) {

    /** How many steps its flames lean back in, upright being the first. */
    static final int LEAN_STEPS = 4;

    private static final PoseNumber NUMBER = new PoseNumber(LEAN_STEPS);

    static MoltenCorePoses numbered(int number) {
        return new MoltenCorePoses(NUMBER.digit(number, 0));
    }

    /** As far as {@code lost} of its health leans it. */
    static MoltenCorePoses hurt(float lost) {
        return new MoltenCorePoses(Math.clamp(Math.round(lost * (LEAN_STEPS - 1)), 0, LEAN_STEPS - 1));
    }

    int number() {
        return NUMBER.of(this.lean);
    }

    /** How far its flames lean back, 0 to 1. */
    double leaning() {
        return (double) this.lean / (LEAN_STEPS - 1);
    }
}
