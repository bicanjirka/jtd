package td.ui.enemy;

/**
 * Which of its bodies the Iron Colossus wears: whether it is emptied, how far its door stands open, in steps, and how
 * many of its stops it has spent, which its seams glow the brighter for. Its frame builder sends the number, its being
 * reads it back.
 */
record ColossusPoses(boolean emptied, int door, int spent) {

    /** Its door is shut or open. */
    static final int DOOR_STEPS = 2;
    /** The most stops its seams count. */
    static final int MOST_SPENT = 3;

    private static final PoseNumber NUMBER = new PoseNumber(2, DOOR_STEPS, MOST_SPENT + 1);

    static ColossusPoses numbered(int number) {
        return new ColossusPoses(NUMBER.digit(number, 0) == 1, NUMBER.digit(number, 1), NUMBER.digit(number, 2));
    }

    int number() {
        return NUMBER.of(this.emptied ? 1 : 0, this.door, Math.min(MOST_SPENT, this.spent));
    }

    /** How far its door stands open, 0 to 1. */
    double open() {
        return (double) this.door / (DOOR_STEPS - 1);
    }
}
