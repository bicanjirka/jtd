package td.ui.render;

/**
 * One piece of Talos's fall.
 *
 * @param size   how long it lies, in board pixels
 * @param facing which way its body lies, from its feet at ({@code x, y}), in radians
 * @param toX    where the ichor runs to, with {@code toY}
 * @param share  how far it has toppled, or how far the ichor has run, 0 to 1
 * @param heat   how hot the ichor still is, 1 as it runs to 0 cooled
 */
public record TalosDraw(Piece piece, float x, float y, float size, float facing, float toX, float toY, float share, float heat)
        implements TalosBossDraw {

    /** What it is. */
    public enum Piece {
        /** Its body, fallen full length. */
        BODY,
        /** The ichor run along the seams of the floor from its ankle to the wall its fall brought down. */
        ICHOR
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
