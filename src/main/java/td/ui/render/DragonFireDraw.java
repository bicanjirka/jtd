package td.ui.render;

/**
 * The fire a loose Dragon pours from the sky round {@code (x, y)} as it flies along {@code heading}: {@code reach} pixels
 * is how near its line it burns, {@code unit} a cell, {@code flown} how many cells it has come since it crossed the board's
 * edge, below 0 on its way there, and {@code left} (0..1) how much is left of a fire cut short.
 * The Dragon's shadow falls on the fire and what it covers, so it is part of it.
 */
public record DragonFireDraw(float x, float y, float heading, float reach, float unit, float flown, float left)
        implements LooseCaptiveDraw {

    /** The last of the fire is gone from a place when the Dragon is this many cells past it. */
    public static final float TAIL_CELLS = 3.1f;
}
