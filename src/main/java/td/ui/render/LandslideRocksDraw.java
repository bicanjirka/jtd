package td.ui.render;

/**
 * Rocks that rain down over a whole board {@code width} by {@code height} pixels as the Landslide breaks, nearest the
 * break first, and lie where they land.
 *
 * @param inAir   whether those still falling, or those that lie
 * @param share   how far on their fall is, 0 to 1
 * @param left    how much of them is left where they lie, 1 to 0
 */
public record LandslideRocksDraw(boolean inAir, float width, float height, float fromX, float fromY,
        float share, float left, int seed) implements LandslideBossDraw {

    /** How many come down. */
    public static final int ROCKS = 30;

    @Override
    public DrawHeight drawHeight() {
        return this.inAir ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
