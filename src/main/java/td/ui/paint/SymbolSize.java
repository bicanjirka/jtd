package td.ui.paint;

/**
 * How large a symbol for the player is on the board, the enemy's belt and the tower's gauge alike: a share of the
 * cell, never shorter on screen than a least size, so it stays legible at a small zoom.
 */
public final class SymbolSize {

    /** The device zoom from which symbols show their full detail; below it a crowd of them is too small for it. */
    public static final double FULL_DETAIL_FROM_ZOOM = 1.5;
    private static final float LEAST_PIXELS = 10f;
    private static final float CELL_SHARE = 0.2f;

    private SymbolSize() {
    }

    /** A symbol's height in board pixels on a board of {@code cell} pixels a cell seen at {@code deviceZoom}. */
    public static float height(float cell, double deviceZoom) {
        return onScreen(CELL_SHARE * cell, deviceZoom);
    }

    /** A symbol's height as a share of the cell, before it is raised to its least size on screen. */
    public static float inCells(float cell) {
        return CELL_SHARE * cell;
    }

    /** {@code height} board pixels, raised to a symbol's least size on screen at {@code deviceZoom}. */
    public static float onScreen(float height, double deviceZoom) {
        return Math.max((float) (LEAST_PIXELS / deviceZoom), height);
    }

    /** Whether symbols seen at {@code deviceZoom} show their full detail. */
    public static boolean fullDetailAt(double deviceZoom) {
        return deviceZoom >= FULL_DETAIL_FROM_ZOOM;
    }
}
