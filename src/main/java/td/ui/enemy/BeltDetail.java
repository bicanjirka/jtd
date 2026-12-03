package td.ui.enemy;

import td.ui.render.BeltSign;

import java.awt.Graphics2D;

/** How much of a belt's signs shows at a zoom: their symbols, or plain beads where a crowd at that size is too small. */
enum BeltDetail {
    SYMBOLS,
    BEADS;

    /** The device zoom from which every belt shows its symbols. */
    static final double SYMBOLS_FROM_ZOOM = 1.5;
    /** A symbol is never shorter on screen than this, and grows with the cell once that is larger. */
    private static final float LEAST_SYMBOL_PIXELS = 10f;
    private static final float SYMBOL_CELL_SHARE = 0.2f;
    private static final float LEAST_BEAD_PIXELS = 2.2f;
    private static final float BEAD_CELL_SHARE = 0.035f;
    private static final double MIN_ZOOM = 1e-3;

    /** A symbol's height in board pixels on a board of {@code cell} pixels a cell seen at {@code deviceZoom}. */
    static float symbolHeight(float cell, double deviceZoom) {
        return onScreen(SYMBOL_CELL_SHARE * cell, deviceZoom);
    }

    /** A symbol's height as a share of the cell, before it is raised to its least size on screen. */
    static float symbolHeightInCells(float cell) {
        return SYMBOL_CELL_SHARE * cell;
    }

    /** {@code height} board pixels, raised to a symbol's least size on screen at {@code deviceZoom}. */
    static float onScreen(float height, double deviceZoom) {
        return Math.max((float) (LEAST_SYMBOL_PIXELS / deviceZoom), height);
    }

    /** {@code height} board pixels as a row of symbols is laid out for them: their size at 1x, the largest in board pixels. */
    static float laidOut(float height) {
        return onScreen(height, 1.0);
    }

    /** The device zoom {@code g2} paints at. */
    static double zoomOf(Graphics2D g2) {
        return Math.max(MIN_ZOOM, g2.getTransform().getScaleX());
    }

    /** A bead's radius in board pixels, as {@link #symbolHeight} is measured. */
    static float beadRadius(float cell, double deviceZoom) {
        return Math.max((float) (LEAST_BEAD_PIXELS / deviceZoom), BEAD_CELL_SHARE * cell);
    }

    /** The detail at {@code deviceZoom}; the enemy the player inspects shows its symbols at any zoom. */
    static BeltDetail at(double deviceZoom, boolean uncapped) {
        return uncapped || deviceZoom >= SYMBOLS_FROM_ZOOM ? SYMBOLS : BEADS;
    }

    /** Whether {@code sign} shows as a bead: what the selected tower applies keeps its symbol. */
    boolean asBead(BeltSign sign) {
        return this == BEADS && !sign.forward();
    }
}
