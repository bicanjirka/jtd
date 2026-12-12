package td.ui.render;

/**
 * One piece of the Iron Colossus's fight.
 *
 * @param size   the ring's radius, the wedge's length, the shell's width or the drop's, in board pixels
 * @param facing the way the wedge runs from its point, or the way the shell faced, in radians
 * @param share  how white the ring has turned, how far open the wedge is, or how far the shell has burst open, 0 to 1
 * @param heat   how strongly the ring shows, or how hot the shell or the drop still is, 1 to 0
 */
public record ColossusDraw(Piece piece, float x, float y, float size, float facing, float share, float heat) implements ColossusBossDraw {

    /** What it is. */
    public enum Piece {
        /** A thin ring on the crossing where it would give way now. */
        RING,
        /** The core's light laid down the lane that crosses where it stands open, one long flat wedge. */
        WEDGE,
        /** The lower shell left standing astride the crossing where it gave way. */
        SHELL,
        /** A drop of slag the Molten Core left behind it, cooling the further back it lies. */
        SLAG
    }

    @Override
    public DrawHeight drawHeight() {
        return this.piece == Piece.SHELL ? DrawHeight.STANDING : DrawHeight.GROUND;
    }
}
