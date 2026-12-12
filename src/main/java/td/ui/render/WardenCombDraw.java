package td.ui.render;

/**
 * The ring of comb round where the Warden lay sealed at ({@code x, y}): a clock that fills with amber cell by cell, clockwise
 * from the top, and the cells her feeds turned red.
 *
 * @param cell    how wide one cell of comb is, in board pixels
 * @param filled  how much of the ring is filled, 0 to 1
 * @param fed     how many of its cells feeds have turned red so far, the last one perhaps in part
 * @param stopped whether it fills no more: the shell broke, and its empty cells are dark
 * @param husk    how far it has drained to husks, 0 to 1
 */
public record WardenCombDraw(float x, float y, float cell, float filled, float fed, boolean stopped, float husk, float alpha)
        implements WardenBossDraw {

    /** How many cells the ring has: those round the one she lies on, and the ring round those. */
    public static final int CELLS = 18;

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
