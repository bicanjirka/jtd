package td.ui.render;

/**
 * A chess piece of the Grandmaster's, or the cut it comes and goes in.
 *
 * @param y     its foot
 * @param tall  how tall it stands, in board pixels
 * @param side  the way it faces or falls, -1 or 1
 * @param share how far through it is, 0 to 1
 */
public record GrandmasterPieceDraw(Piece piece, float x, float y, float tall, int side, float share) implements GrandmasterBossDraw {

    /** What it is, and what its share counts. */
    public enum Piece {
        /** A knight about to be sent, coming up. */
        RISING_KNIGHT,
        /** A knight taken, toppling. */
        TAKEN_KNIGHT,
        /** The king it was, toppling. */
        KING,
        /** The cut in which it is gone, or back. */
        CUT
    }

    /** When a knight taken has come down on its side. */
    public static final float TOPPLED = 0.45f;

    @Override
    public DrawHeight drawHeight() {
        return switch (this.piece) {
            // One taken lies over the body it was, which fades under it.
            case RISING_KNIGHT, TAKEN_KNIGHT -> DrawHeight.STANDING;
            case KING, CUT -> DrawHeight.LOW_AIR;
        };
    }
}
