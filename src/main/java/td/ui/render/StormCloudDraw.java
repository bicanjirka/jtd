package td.ui.render;

/**
 * A Storm Cloud: its puffs {@link #HEIGHT_CELLS} over the ground at {@code x, y}, {@code alpha} opaque as it forms and
 * goes; {@code scale} is a cell in pixels, {@code seed} shapes it.
 */
public record StormCloudDraw(float x, float y, float alpha, int scale, int seed) implements SpellDraw {

    /** How high over the ground it hangs, in cells: its bolts fall from there. */
    public static final float HEIGHT_CELLS = 1.8f;
}
