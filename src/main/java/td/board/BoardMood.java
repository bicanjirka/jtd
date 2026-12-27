package td.board;

/**
 * What a boss's fight makes of the board it is fought on.
 *
 * @param groundOpened whether the ground opens in the dark as its motif does, its cracks torn and lit or its storm still:
 *                     for a boss that belongs to the level whose ground it is
 */
public record BoardMood(Darkness darkness, boolean groundOpened) {

    private static final BoardMood CALM = dark(Darkness.NONE);

    /** The level's own board. */
    public static BoardMood calm() {
        return CALM;
    }

    /** The ground as dark as {@code darkness}, which any boss may make any level's. */
    public static BoardMood dark(Darkness darkness) {
        return new BoardMood(darkness, false);
    }

    public BoardMood withGroundOpened() {
        return new BoardMood(this.darkness, true);
    }

    /** Of two fights at once, the darker one's mood shows; of two as dark, one that opens the ground. */
    public BoardMood darker(BoardMood other) {
        int darker = other.darkness.compareTo(this.darkness);
        return darker > 0 || darker == 0 && other.groundOpened && !this.groundOpened ? other : this;
    }
}
