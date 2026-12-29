package td.ui.tower;

import td.path.Vec2;
import td.ui.render.LoftDraw;

/**
 * The way of a bowman's arrow over the board, in pixels: from his bow on the roof up a low arc and point first down onto
 * where it was shot at.
 */
public final class ArrowArc {

    /** How high it climbs over the straight way down from the bow, in cells, and how much more for each cell it flies. */
    private static final double RISE = 0.3;
    private static final double RISE_PER_CELL = 0.19;
    /** The step its heading is taken over, as a share of its way. */
    private static final double STEP = 0.02;

    private final Vec2 from;
    private final Vec2 to;
    private final double launch;
    private final double peak;

    private ArrowArc(Vec2 from, Vec2 to, double launch, double peak) {
        this.from = from;
        this.to = to;
        this.launch = launch;
        this.peak = peak;
    }

    /** The arc of {@code archer}'s arrow from the building whose cells' middle is {@code building} to {@code to}, {@code scale} pixels a cell. */
    public static ArrowArc of(Vec2 building, int archer, Vec2 to, int scale) {
        Vec2 foot = new Vec2(building.x() + LoftDraw.aside(archer) * scale, building.y());
        double cells = Math.hypot(to.x() - foot.x(), to.y() - foot.y()) / scale;
        return new ArrowArc(foot, to, (LoftDraw.BOW_HIGH - 0.5) * scale, (RISE + RISE_PER_CELL * cells) * scale);
    }

    /** The point on the ground it is over once it has flown {@code flown} of its way. */
    Vec2 over(double flown) {
        return new Vec2(this.from.x() + (this.to.x() - this.from.x()) * flown, this.from.y() + (this.to.y() - this.from.y()) * flown);
    }

    double lift(double flown) {
        return this.launch * (1 - flown) + this.peak * 4 * flown * (1 - flown);
    }

    /** Where it points on the screen, in radians. */
    public double heading(double flown) {
        double[] way = this.way(flown);
        return Math.atan2(way[1] - way[2], way[0]);
    }

    /** How much of its length shows to an eye that looks down the board from the south. */
    double seen(double flown) {
        double[] way = this.way(flown);
        return Math.min(1, Math.hypot(way[0], way[1] - way[2]) / Math.max(1e-6, Math.hypot(Math.hypot(way[0], way[1]), way[2])));
    }

    /** How it moves there: across, down the board, and up. */
    private double[] way(double flown) {
        double a = Math.clamp(flown, STEP, 1 - STEP) - STEP;
        double b = a + 2 * STEP;
        return new double[] {(this.to.x() - this.from.x()) * 2 * STEP, (this.to.y() - this.from.y()) * 2 * STEP, this.lift(b) - this.lift(a)};
    }
}
