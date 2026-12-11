package td.ui.render;

/**
 * A piece of the rift the Monolith brings with it.
 *
 * @param x     its middle across
 * @param y     its middle, or for what stands its foot, up and down
 * @param reach how far the piece goes at its most, in board pixels
 * @param share how far along or how wide open the piece is, 0 to 1
 * @param seconds the wall clock
 */
public record MonolithDraw(Piece piece, float x, float y, float reach, float share, float seconds, boolean last,
                           float alpha) implements MonolithBossDraw {

    /** What opens. */
    public enum Piece {
        /** The hole it drags under it. */
        VOID,
        /** The mouth that waits where its path ends, wider the nearer it comes. */
        MAW,
        /** Its end: the rift opens where it stood and takes its stones back. */
        TAKEN,
        /** The mouth at its path's end once it is taken, closing on what its stones fell into. */
        WEDGED
    }

    @Override
    public DrawHeight drawHeight() {
        return this.piece == Piece.TAKEN ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
