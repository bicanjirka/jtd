package td.ui.render;

import td.path.ArcLengthPath;

/**
 * The seam the Monolith tears along its course: lit cell by cell behind it, a hairline ahead.
 *
 * @param course  what it walks, its seam drawn through a point every {@link #STEP_CELLS} of a cell
 * @param cell    a cell, in board pixels
 * @param litFrom how far along the course the lit part begins, in board pixels
 * @param litTo   how far along it ends: the end of the cell it stands on
 * @param width   how wide the lit part is torn, in board pixels
 * @param head    how bright the cell that last lit still is, 0 to 1
 * @param flare   how bright the whole lit part flares as it tears wider, 0 to 1
 * @param hair    how plain the hairline ahead of it is, 0 to 1
 */
public record MonolithSeamDraw(ArcLengthPath course, float cell, float litFrom, float litTo, float width, float head, float flare,
                               float hair, boolean last, float alpha) implements MonolithBossDraw {

    /** How far apart the points of its seam are, in cells. */
    public static final float STEP_CELLS = 0.25f;

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
