package td.ui.render;

import td.path.PathColor;

/**
 * One path marker in the path's {@code color}, dimmed or brightened by {@code brightness}, shown at {@code strength} of
 * it (0 to 1). Every marker has a facing, so any shape can be direction-sensitive.
 *
 * @param comesWithGround whether its road opens with the stage of the place the frame shows, and nobody walks it yet: it shows
 *                        as that stage's ground reaches it
 */
public record PathMarkerDraw(PathMarkerShape shape, PathMarkerBrightness brightness, PathColor color, float x,
                             float y, double facingRadians, float size, float strength, boolean comesWithGround) {

    /**
     * How far to either side of a lane's middle the strip of its own marks runs, in cells: all of them but the tips of the
     * chevrons' wings. What lies on a lane or along it keeps off this, by a margin of its own.
     */
    public static final double STRIP_CELLS = 0.11;
    /** How far a chevron's wings reach to either side, in its size. */
    public static final float CHEVRON_WINGS = 1.2f;

    /** It flaring up in {@code light}. */
    public PathMarkerDraw flaring(PathColor light, float size, float strength) {
        return new PathMarkerDraw(this.shape, PathMarkerBrightness.MOVING, light, this.x, this.y, this.facingRadians, size, strength, this.comesWithGround);
    }

    public PathMarkerDraw withStrength(float strength) {
        return new PathMarkerDraw(this.shape, this.brightness, this.color, this.x, this.y, this.facingRadians, this.size, strength, this.comesWithGround);
    }
}
