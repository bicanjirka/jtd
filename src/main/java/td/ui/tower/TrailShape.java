package td.ui.tower;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.FlightTrail;

import java.awt.geom.Path2D;
import java.util.Arrays;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * The way a shot came, in cells round its head, as a smooth curve its tail is cut from. An age on it runs from 0 at the
 * head to 1 at the end of a whole tail; what is laid on it keeps its place over the board while the head flies on.
 */
final class TrailShape {

    private static final int STEPS = 26;
    /** Two points nearer in age than this are one. */
    private static final double TOGETHER = 1e-3;

    private final double[] xs;
    private final double[] ys;
    private final double[] ages;
    private final double laid;
    private final double reach;
    private final int seed;
    private final double from;

    /**
     * The way of {@code trail}, {@code unit} pixels to a cell, its tail beginning {@code behind} cells behind the
     * head.
     */
    TrailShape(FlightTrail trail, double unit, double behind) {
        List<FlightTrail.Point> points = trail.points();
        FlightTrail.Point head = points.getFirst();
        int n = 0;
        double[] x = new double[points.size()];
        double[] y = new double[points.size()];
        double[] age = new double[points.size()];
        for (FlightTrail.Point point : points) {
            if (n == 0 || point.age() - age[n - 1] > TOGETHER) {
                x[n] = (point.x() - head.x()) / unit;
                y[n] = (point.y() - head.y()) / unit;
                age[n++] = point.age();
            }
        }
        this.xs = Arrays.copyOf(x, n);
        this.ys = Arrays.copyOf(y, n);
        this.ages = Arrays.copyOf(age, n);
        this.laid = trail.laid();
        this.reach = trail.reach();
        this.seed = trail.seed();
        this.from = this.ageAt(behind);
    }

    /** Whether there is anything of a tail yet. */
    boolean shows() {
        return this.xs.length > 1 && this.reach - this.from > TOGETHER;
    }

    /** How old the way is where it lies {@code far} cells from the head, as the crow flies. */
    private double ageAt(double far) {
        for (int i = 1; i < this.xs.length; i++) {
            double before = Math.hypot(this.xs[i - 1], this.ys[i - 1]);
            double there = Math.hypot(this.xs[i], this.ys[i]);
            if (there >= far) {
                return this.ages[i - 1] + (this.ages[i] - this.ages[i - 1]) * (far - before) / Math.max(1e-9, there - before);
            }
        }
        return this.reach;
    }

    /** The age {@code t} of the way along the shown tail. */
    double ageOf(double t) {
        return this.from + (this.reach - this.from) * t;
    }

    /**
     * How much of its room a tail that is {@code roomy} cells long has, 0 to 1: less where the way turns back on
     * itself before the eye and what grows from it would crowd.
     */
    double room(double roomy) {
        double far = 0;
        for (int i = 1; i < this.xs.length; i++) {
            far = Math.max(far, Math.hypot(this.xs[i], this.ys[i]));
        }
        return Math.min(1, far / roomy);
    }

    /** How long the shown tail is on screen from end to end, in cells, as the crow flies. */
    double span() {
        Place foot = this.at(this.from, 0);
        Place end = this.at(this.reach, 0);
        return Math.hypot(end.x() - foot.x(), end.y() - foot.y());
    }

    double chance(int index) {
        return Noise.of(this.seed, index);
    }

    /** A place by the way: where it lies, and the unit step from there back the way the shot came. */
    record Place(double x, double y, double backX, double backY) {

        double[] xy() {
            return new double[] {this.x, this.y};
        }
    }

    /** The place {@code age} back, {@code aside} of the way. */
    Place at(double age, double aside) {
        int i = 0;
        while (i < this.ages.length - 2 && this.ages[i + 1] < age) {
            i++;
        }
        double span = this.ages[i + 1] - this.ages[i];
        double t = Math.clamp((age - this.ages[i]) / span, 0, 1);
        double x = this.along(this.xs, i, t, span);
        double y = this.along(this.ys, i, t, span);
        double dx = this.slope(this.xs, i, t, span);
        double dy = this.slope(this.ys, i, t, span);
        double length = Math.max(1e-9, Math.hypot(dx, dy));
        return new Place(x - dy / length * aside, y + dx / length * aside, dx / length, dy / length);
    }

    private double tangent(double[] v, int i) {
        int from = Math.max(0, i - 1);
        int to = Math.min(this.ages.length - 1, i + 1);
        return (v[to] - v[from]) / (this.ages[to] - this.ages[from]);
    }

    private double along(double[] v, int i, double t, double span) {
        double t2 = t * t;
        double t3 = t2 * t;
        return v[i] * (2 * t3 - 3 * t2 + 1) + this.tangent(v, i) * span * (t3 - 2 * t2 + t)
                + v[i + 1] * (3 * t2 - 2 * t3) + this.tangent(v, i + 1) * span * (t3 - t2);
    }

    private double slope(double[] v, int i, double t, double span) {
        double t2 = t * t;
        return v[i] * (6 * t2 - 6 * t) + this.tangent(v, i) * span * (3 * t2 - 4 * t + 1)
                + v[i + 1] * (6 * t - 6 * t2) + this.tangent(v, i + 1) * span * (3 * t2 - 2 * t);
    }

    /** A band {@code half} wide to each side of a line {@code aside} of the way. */
    Path2D.Double strand(double share, DoubleUnaryOperator half, DoubleUnaryOperator aside) {
        return this.band(share, t -> half.applyAsDouble(t) + aside.applyAsDouble(t),
                t -> half.applyAsDouble(t) - aside.applyAsDouble(t));
    }

    /**
     * A band along {@code share} of the tail, out to {@code left} and {@code right} of the way, each a width in cells
     * by how far back along the band it is, 0 to 1.
     */
    Path2D.Double band(double share, DoubleUnaryOperator left, DoubleUnaryOperator right) {
        Place[] back = new Place[STEPS];
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i <= STEPS; i++) {
            double t = (double) i / STEPS;
            Place a = this.at(this.ageOf(share * t), left.applyAsDouble(t));
            FlatShapes.to(p, a.x(), a.y());
            if (i < STEPS) {
                back[i] = this.at(this.ageOf(share * t), -right.applyAsDouble(t));
            }
        }
        for (int i = STEPS - 1; i >= 0; i--) {
            p.lineTo(back[i].x(), back[i].y());
        }
        p.closePath();
        return p;
    }

    Path2D.Double band(double share, DoubleUnaryOperator half) {
        return this.band(share, half, half);
    }

    /** How far along everything ever laid the point {@code t} of the shown tail lies: fixed over the board. */
    double laidAt(double t) {
        return this.laid - this.ageOf(t);
    }

    /** Hands {@code piece} each of what is laid every {@code gap} of a tail and still shows, the oldest first. */
    void each(double gap, Piece piece) {
        int first = (int) Math.ceil((this.laid - this.reach) / gap);
        int last = (int) Math.floor((this.laid - this.from) / gap);
        for (int k = first; k <= last; k++) {
            double age = this.laid - k * gap;
            piece.lay(k, age, Math.clamp((age - this.from) / (this.reach - this.from), 0, 1));
        }
    }

    /** One thing laid on a tail: its number, its age, and how far back it is of what shows, 0 to 1. */
    interface Piece {
        void lay(int k, double age, double t);
    }
}
