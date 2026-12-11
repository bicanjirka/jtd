package td.ui.enemy;

/**
 * Which of its bodies a double of the Untouchable wears: a stance of its own for each, walking and
 * standing, and one for a lunge. They are
 * numbered on from the bodies it wears itself; its frame builder hands the number out and its being reads it.
 */
final class UntouchablePoses {

    /** How many stances there are, one a double. */
    static final int STANCES = 5;
    /** How a double stands, then its stance. The boss's own bodies have the numbers of {@link BossPoses}. */
    private static final PoseNumber NUMBER = new PoseNumber(Stands.values().length, BossPoses.BODIES);

    private enum Stands {
        ITSELF, WALKS, STANDS, LUNGES
    }

    private UntouchablePoses() {
    }

    /** The number of the double that takes {@code stance} as it walks. */
    static int walking(int stance) {
        return NUMBER.of(Stands.WALKS.ordinal(), stance);
    }

    /** The number of the double that takes {@code stance}, standing still. */
    static int standing(int stance) {
        return NUMBER.of(Stands.STANDS.ordinal(), stance);
    }

    /** The number of a double that lunges, all in one stance. */
    static int lunging() {
        return NUMBER.of(Stands.LUNGES.ordinal(), STANCES);
    }

    static boolean isSecond(int number) {
        return NUMBER.digit(number, 0) != Stands.ITSELF.ordinal();
    }

    /** Whether a double of {@code number} walks, rather than stands or lunges. */
    static boolean walks(int number) {
        return NUMBER.digit(number, 0) == Stands.WALKS.ordinal();
    }

    /** The stance {@code number} takes; {@link #STANCES} for a lunge. */
    static int stanceOf(int number) {
        return NUMBER.digit(number, 1);
    }
}
