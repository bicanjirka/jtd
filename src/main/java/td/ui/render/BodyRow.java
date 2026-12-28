package td.ui.render;

/**
 * Where a body on the board is painted, and with it all that lies on it, wraps it or strikes it: every draw of an enemy
 * is placed through the row of that enemy, whoever builds it, so whatever hides the body hides the rest just as much.
 * What the player reads off it, and what lies on the ground, keep their own heights.
 *
 * @param foot    the row in the board's paint order
 * @param covered whether it is under something that stands, or inside it: then what is nearer the eye than the body, as
 *                the ice or the egg round it is, stays between that thing's back and its front as well
 */
public record BodyRow(float foot, boolean covered) {

    /** Under a piece there is less than a pixel of row for a whole file, so what is laid round one body keeps within this of it. */
    private static final float SLOT = 0.001f;

    /** One that stands in the open at {@code foot}, or before whatever stands there. */
    public static BodyRow open(float foot) {
        return new BodyRow(foot, false);
    }

    /** One between the back and the front of what it is under, at {@code foot}. */
    static BodyRow under(float foot) {
        return new BodyRow(foot, true);
    }

    /** {@code draw}, of this body, in the paint order. */
    public PlacedDraw place(BoardDraw draw) {
        return this.place(draw, 0f);
    }

    /** The same {@code nearer} the eye than what else is of the body at its height, or behind it where that is negative; in rows. */
    public PlacedDraw place(BoardDraw draw, float nearer) {
        PlacedDraw open = PlacedDraw.of(draw, this.foot + nearer);
        if (!this.covered) {
            return open;
        }
        float within = this.foot + Math.clamp(nearer / 2, -SLOT, SLOT);
        return switch (open.height()) {
            case STANDING -> new PlacedDraw(DrawHeight.STANDING, within, draw);
            case LOW_AIR -> new PlacedDraw(DrawHeight.STANDING, within + 2 * SLOT, draw);
            case GROUND, SIGNAL, HIGH_AIR, NUMBER -> open;
        };
    }
}
