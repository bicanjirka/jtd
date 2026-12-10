package td.board;

/** How far a boss's fight has darkened the board's ground, lightest first: {@link #NONE} is the level's own light. */
public enum Darkness {
    NONE,
    DIM,
    DARK,
    BLACK;

    /** From 0 in the level's own light to 1 on black ground. */
    public float share() {
        return (float) this.ordinal() / BLACK.ordinal();
    }
}
