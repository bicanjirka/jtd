package td.ui.render;

/**
 * A piece of the Long Winter at one place.
 *
 * @param reach how far it goes at its most, in board pixels
 * @param share how far along or how full it is, 0 to 1
 */
public record WinterDraw(Piece piece, float x, float y, float reach, float share, float alpha) implements LongWinterBossDraw {

    /** What of it. */
    public enum Piece {
        /** The ice on the ground under it. */
        SHEET,
        /** Its end: it freezes over and cracks. */
        STATUE,
        /** What grows once it is gone. */
        SPRING
    }

    @Override
    public DrawHeight drawHeight() {
        return this.piece == Piece.STATUE ? DrawHeight.STANDING : DrawHeight.GROUND;
    }
}
