package td.ui.render;

/**
 * A Storm Cloud hanging {@link #HEIGHT_CELLS} over the ground at {@code x, y}, as far {@code formed} as it builds up and
 * with as much {@code left} as it breaks up, lit beneath as far as {@code lit} by a strike; {@code scale} is a cell in
 * pixels, {@code seed} shapes it.
 */
public record StormCloudDraw(float x, float y, float formed, float left, float lit, int scale, int seed)
        implements SpellDraw {

    /** How high over the ground it hangs, in cells: over its own ring, so that the two read as one spell. */
    public static final float HEIGHT_CELLS = 1.2f;
    /** How far it reaches from its middle, in cells. */
    public static final float SIZE_CELLS = 1.0f;
    /** How far under its middle its base lies, as a share of its size: its bolts leave from there. */
    public static final float BASE_SHARE = 0.13f;
}
