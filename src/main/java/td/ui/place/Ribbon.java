package td.ui.place;

import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** The ground along a road as feet take it: its line with the corners cut, and bands along it whose two sides each go their own way. Measured in cells. */
final class Ribbon {

    /** How many steps of the line on either side of a point it is drawn toward, which cuts the corners. */
    private static final int CUT = 2;
    /** How finely the side of a band is cut. */
    private static final double TURN = 0.3;

    private final List<Vec2> line;

    /** How far a band reaches to a {@code side}, -1 for the left and 1 for the right, {@code along} its road. */
    @FunctionalInterface
    interface Reach {
        double at(double along, int side);
    }

    Ribbon(List<Vec2> walked) {
        this(walked, 0);
    }

    /** One that strays from the line by up to {@code sway} to either side, as those do who walk where nobody has marked the way. */
    Ribbon(List<Vec2> walked, double sway) {
        List<Vec2> cut = cut(walked);
        this.line = cut;
        if (sway > 0) {
            List<Vec2> strayed = new ArrayList<>();
            for (int i = 0; i < cut.size(); i++) {
                strayed.add(this.at(i * HiveRoads.STEP, 2 * sway * (wander(i * HiveRoads.STEP, 1.7, walked.size()) - 0.5)));
            }
            cut.clear();
            cut.addAll(strayed);
        }
    }

    private static List<Vec2> cut(List<Vec2> walked) {
        List<Vec2> line = new ArrayList<>();
        for (int i = 0; i < walked.size(); i++) {
            int near = Math.min(CUT, Math.min(i, walked.size() - 1 - i));
            double x = 0;
            double y = 0;
            for (Vec2 at : walked.subList(i - near, i + near + 1)) {
                x += at.x() / (2 * near + 1);
                y += at.y() / (2 * near + 1);
            }
            line.add(new Vec2(x, y));
        }
        return line;
    }

    double length() {
        return (this.line.size() - 1) * HiveRoads.STEP;
    }

    /** How far along it the first point lies that {@code is} true of, or its length if it is of none. */
    double until(double from, Predicate<Vec2> is) {
        for (int i = (int) Math.ceil(from / HiveRoads.STEP); i < this.line.size(); i++) {
            if (is.test(this.line.get(i))) {
                return i * HiveRoads.STEP;
            }
        }
        return this.length();
    }

    /** The spot {@code along} it and {@code aside}, to the right of who walks it. */
    Vec2 at(double along, double aside) {
        double steps = Math.clamp(along / HiveRoads.STEP, 0, this.line.size() - 1.001);
        int i = (int) steps;
        Vec2 a = this.line.get(i);
        Vec2 b = this.line.get(i + 1);
        Vec2 way = this.way(steps);
        return new Vec2(a.x() + (b.x() - a.x()) * (steps - i) - way.y() * aside, a.y() + (b.y() - a.y()) * (steps - i) + way.x() * aside);
    }

    /** How far {@code from} is from it. */
    double away(Vec2 from) {
        return this.line.stream().mapToDouble(at -> Math.hypot(at.x() - from.x(), at.y() - from.y())).min().orElse(Double.MAX_VALUE);
    }

    /** Which way it runs there, one cell long. */
    Vec2 heading(double along) {
        return this.way(Math.clamp(along / HiveRoads.STEP, 0, this.line.size() - 1.001));
    }

    private Vec2 way(double steps) {
        Vec2 a = this.line.get(Math.clamp((int) Math.floor(steps), 0, this.line.size() - 2));
        Vec2 b = this.line.get(Math.clamp((int) Math.floor(steps) + 1, 1, this.line.size() - 1));
        Vec2 before = this.line.get(Math.max(0, (int) Math.floor(steps) - 1));
        Vec2 after = this.line.get(Math.min(this.line.size() - 1, (int) Math.floor(steps) + 2));
        double share = steps - Math.floor(steps);
        double x = (b.x() - before.x()) * (1 - share) + (after.x() - a.x()) * share;
        double y = (b.y() - before.y()) * (1 - share) + (after.y() - a.y()) * share;
        double length = Math.max(1e-6, Math.hypot(x, y));
        return new Vec2(x / length, y / length);
    }

    /** By how much it bends round {@code along}, from 0 for straight on to 1 for a corner. */
    double bend(double along) {
        Vec2 in = this.heading(along - 0.7);
        Vec2 out = this.heading(along + 0.7);
        return Math.clamp((1 - in.x() * out.x() - in.y() * out.y()) * 1.2, 0, 1);
    }

    /**
     * The band from {@code from} to {@code to} that reaches as far to a side as {@code half} tells of a spot along it and a side,
     * -1 or 1. It comes out of nothing over its first {@code in} cells and goes into nothing over its last {@code out}, one side before the other.
     */
    Shape band(double from, double to, double in, double out, Reach half) {
        int turns = Math.max(3, (int) Math.round((to - from) / TURN));
        double[][] rim = new double[2 * turns + 2][];
        for (int i = 0; i <= turns; i++) {
            double along = from + (to - from) * i / turns;
            for (int side = -1; side <= 1; side += 2) {
                double lag = side > 0 ? 0.3 : 0;
                double full = Math.min(in == 0 ? 1 : Easing.inOut(((along - from) / in - lag) / 0.7), out == 0 ? 1 : Easing.inOut(((to - along) / out - 0.3 + lag) / 0.7));
                Vec2 at = this.at(along, side * (0.004 + full * half.at(along, side)));
                rim[side < 0 ? i : 2 * turns + 1 - i] = new double[] {at.x(), at.y()};
            }
        }
        return FlatShapes.smooth(rim);
    }

    /** A mark along it from {@code from} to {@code to}, {@code aside} to its right and {@code wide} in its middle, thin at both ends. */
    Shape mark(double from, double to, double aside, double wide) {
        int turns = Math.max(2, (int) Math.round((to - from) / TURN));
        double[][] rim = new double[2 * turns][];
        for (int i = 0; i <= turns; i++) {
            double along = from + (to - from) * i / turns;
            double half = wide / 2 * Math.sqrt(Math.sin(Math.PI * i / turns)) + 0.002;
            Vec2 left = this.at(along, aside - half);
            rim[i] = new double[] {left.x(), left.y()};
            if (i > 0 && i < turns) {
                Vec2 right = this.at(along, aside + half);
                rim[2 * turns - i] = new double[] {right.x(), right.y()};
            }
        }
        return FlatShapes.smooth(rim);
    }

    /** A number from 0 to 1 that wanders as {@code along} goes on, over about {@code each} cells from one turn to the next. */
    static double wander(double along, double each, int seed) {
        double at = along / each;
        int i = (int) Math.floor(at);
        double t = at - i;
        double eased = t * t * (3 - 2 * t);
        return Noise.of(seed, i + 1000) * (1 - eased) + Noise.of(seed, i + 1001) * eased;
    }
}
