package td.ui.render;

/**
 * What the Long Winter makes of a whole board {@code width} by {@code height} pixels.
 *
 * @param grown   how far winter has got with it, 0 to 1
 * @param seconds the wall clock
 */
public record WinterBoardDraw(Piece piece, float width, float height, float grown, float seconds) implements LongWinterBossDraw {

    /** What of it. */
    public enum Piece {
        /** Crystals of frost in over the ground from its edges, longest in its corners. */
        FROST,
        /** Long tails of snow on the wind over all of it. */
        WIND
    }

    @Override
    public DrawHeight drawHeight() {
        return this.piece == Piece.WIND ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
