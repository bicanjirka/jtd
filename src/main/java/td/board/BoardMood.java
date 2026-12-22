package td.board;

/**
 * What a boss's fight makes of the board it is fought on.
 *
 * @param groundOpened whether the ground's own motif opens and gives off light in the dark: for a boss that belongs to
 *                     the level whose ground it is
 * @param groundTurned whether the ground's own motif lies turned over, as the level's lanes run while a fight has turned
 *                     them
 */
public record BoardMood(Darkness darkness, boolean groundOpened, boolean groundTurned) {

    private static final BoardMood CALM = dark(Darkness.NONE);

    /** The level's own board. */
    public static BoardMood calm() {
        return CALM;
    }

    /** The ground as dark as {@code darkness}, which any boss may make any level's. */
    public static BoardMood dark(Darkness darkness) {
        return new BoardMood(darkness, false, false);
    }

    public BoardMood withGroundOpened() {
        return new BoardMood(this.darkness, true, this.groundTurned);
    }

    public BoardMood withGroundTurned(boolean turned) {
        return turned == this.groundTurned ? this : new BoardMood(this.darkness, this.groundOpened, turned);
    }

    /** Of two fights at once, the darker one's mood shows; of two as dark, one that opens the ground. */
    public BoardMood darker(BoardMood other) {
        int darker = other.darkness.compareTo(this.darkness);
        return darker > 0 || darker == 0 && other.groundOpened && !this.groundOpened ? other : this;
    }
}
