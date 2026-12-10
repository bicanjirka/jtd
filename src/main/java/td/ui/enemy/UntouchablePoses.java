package td.ui.enemy;

/**
 * Which of its bodies a double of the Untouchable wears: a stance of its own for each, and one for a lunge. They are
 * numbered on from the bodies it wears itself; its frame builder hands the number out and its being reads it.
 */
final class UntouchablePoses {

    /** How many stances there are, one a double. */
    static final int STANCES = 5;
    private static final int FIRST = 3 * BossPoses.WEARS;

    private UntouchablePoses() {
    }

    /** The number of the double that takes {@code stance}. */
    static int second(int stance) {
        return FIRST + stance;
    }

    /** The number of a double that lunges. */
    static int lunging() {
        return FIRST + STANCES;
    }

    static boolean isSecond(int number) {
        return number >= FIRST;
    }

    /** The stance {@code number} takes; {@link #STANCES} for a lunge. */
    static int stanceOf(int number) {
        return number - FIRST;
    }
}
