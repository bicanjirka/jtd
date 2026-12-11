package td.ui.enemy;

/**
 * Which of its bodies a double of the Untouchable wears: a stance of its own for each, walking and
 * standing, and one for a lunge. They are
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

    /** The number of the double that takes {@code stance}, standing still. */
    static int standing(int stance) {
        return FIRST + STANCES + 1 + stance;
    }

    /** The number of a double that lunges. */
    static int lunging() {
        return FIRST + STANCES;
    }

    static boolean isSecond(int number) {
        return number >= FIRST;
    }

    /** Whether a double of {@code number} walks, rather than stands or lunges. */
    static boolean walks(int number) {
        return number < lunging();
    }

    /** The stance {@code number} takes; {@link #STANCES} for a lunge. */
    static int stanceOf(int number) {
        return number > lunging() ? number - lunging() - 1 : number - FIRST;
    }
}
