package td.ui.render;

/**
 * The wood that springs up over a whole board {@code width} by {@code height} pixels from where a Landslide ended,
 * {@code seconds} after it did, {@code left} of it still standing.
 */
public record LandslideForestDraw(float fromX, float fromY, float width, float height, float seconds, float left)
        implements LandslideBossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
