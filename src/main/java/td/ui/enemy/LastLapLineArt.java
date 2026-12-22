package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.BoltShapes;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.LastLapLineDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * Paints the line the Last Lap leaves: a flat band torn where it begins and barred where it is cut off, white streaks
 * along it with a dark arrow before each, since it hides the lane's own. Nothing of it lies beside the band, where those
 * walking the lane carry their bars and ranks.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LastLapLineArt {

    /** By the heat of the line: its tone, and in cells how wide its band and its core are. */
    private static final List<Heat> HEATS = List.of(
            new Heat(new Color(0x176F6B), 0.24, 0.1),
            new Heat(new Color(0x1B938B), 0.38, 0.14),
            new Heat(new Color(0x22BDB1), 0.56, 0.19),
            new Heat(LastLapBeing.LIT, 0.62, 0.26));
    /** In cells: how far apart it is bent, how long its torn beginning is, and how much of that each of its teeth lacks. */
    private static final double JOINT = 0.15;
    private static final double TORN = 0.35;
    private static final double[] TEETH = {0.45, 0, 0.7};
    /** An arrow on it: its tone, and in cells how far it reaches along and, where the band is that wide, aside, and how thick it is. */
    private static final Color ARROW = new Color(0x0A2A30);
    private static final double ARROW_LONG = 0.17;
    private static final double ARROW_OUT = 0.17;
    private static final double ARROW_THICK = 0.13;
    /** In cells: how far the white streaks lie apart and how long each takes to come to its width, from what share of it. */
    private static final double STREAKS_APART = 2.2;
    private static final double STREAK_POINT = 0.8;
    private static final double STREAK_BEGINS = 0.5;
    /** In cells: how far the bar where it is cut off reaches out from its edge, and how thick it is. */
    private static final double BAR_OUT = 0.1;
    private static final double BAR_THICK = 0.09;

    private record Heat(Color tone, double wide, double core) {
    }

    private LastLapLineArt() {
    }

    static void paint(Graphics2D g2, LastLapLineDraw draw, int scale) {
        Heat heat = HEATS.get(draw.heat());
        Path2D.Double bands = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double cores = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Path2D.Double arrows = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (LastLapLineDraw.Stretch stretch : draw.stretches()) {
            Course course = Course.of(stretch, scale);
            double torn = draw.isCut() ? Math.min(TORN, course.cells() / 2) : course.cells();
            if (draw.isCut()) {
                bands.append(course.band(torn, course.cells(), 0, _ -> heat.wide() / 2), false);
                addTeeth(bands, course, heat, torn);
                addStreaks(cores, arrows, course, heat, torn);
                cores.append(course.band(Math.max(0, course.cells() - BAR_THICK), course.cells(), 0, _ -> heat.wide() / 2 + BAR_OUT), false);
            } else {
                bands.append(course.band(0, course.cells(), 0, along -> heat.wide() / 2 * along / torn), false);
                cores.append(course.band(0, course.cells(), 0, along -> heat.core() / 2 * along / torn), false);
            }
        }
        g2.setColor(heat.tone());
        g2.fill(bands);
        g2.setColor(LastLapBeing.HOT);
        g2.fill(cores);
        g2.setColor(ARROW);
        g2.fill(arrows);
    }

    /** What is left of it where it is torn off. */
    private static void addTeeth(Path2D into, Course course, Heat heat, double torn) {
        double wide = heat.wide() / TEETH.length;
        for (int i = 0; i < TEETH.length; i++) {
            double begins = torn * TEETH[i];
            // Each runs on under the band, so that no seam shows.
            double ends = Math.min(course.cells(), torn * 1.2);
            into.append(course.band(begins, ends, (i - (TEETH.length - 1) / 2.0) * wide, along -> wide / 2 * Math.min(1, along / (torn - begins))), false);
        }
    }

    /** The white streaks along it and the arrows between them, each lying where it lies on the lane however much of the line there is. */
    private static void addStreaks(Path2D into, Path2D arrows, Course course, Heat heat, double torn) {
        for (int n = (int) Math.floor(course.from() / STREAKS_APART) - 1; n * STREAKS_APART < course.to(); n++) {
            double begins = Math.max(0, (n + streakShift(n)) * STREAKS_APART - course.from());
            double ends = Math.min(course.cells(), (n + 1 + streakShift(n + 1)) * STREAKS_APART - course.from());
            if (ends > begins) {
                into.append(course.band(begins, ends, 0, along -> heat.core() / 2
                        * Math.min(Math.min(1, STREAK_BEGINS + (1 - STREAK_BEGINS) * along / STREAK_POINT), (begins + along) / torn)), false);
            }
            if (begins > torn + ARROW_LONG && begins < course.cells() - ARROW_LONG - BAR_THICK) {
                arrows.append(course.arrow(begins, Math.min(ARROW_OUT, heat.wide() / 2)), false);
            }
        }
    }

    /** How far the {@code n}th streak begins from its even place, as a share of how far they lie apart. */
    private static double streakShift(int n) {
        return 0.6 * (Noise.of(n) - 0.5);
    }

    /** One stretch, measured in cells; {@code reached} is how far along it each of its corners lies. */
    private record Course(List<Vec2> corners, double[] reached, double from, double cell) {

        static Course of(LastLapLineDraw.Stretch stretch, double cell) {
            List<Vec2> corners = stretch.corners();
            double[] reached = new double[corners.size()];
            for (int i = 1; i < reached.length; i++) {
                reached[i] = reached[i - 1] + Math.hypot(corners.get(i).x() - corners.get(i - 1).x(), corners.get(i).y() - corners.get(i - 1).y()) / cell;
            }
            return new Course(corners, reached, stretch.from() / cell, cell);
        }

        double cells() {
            return this.reached[this.reached.length - 1];
        }

        double to() {
            return this.from + this.cells();
        }

        /** The step along it, one cell long, {@code at} of it. */
        private double[] step(double at) {
            int corner = this.cornerBefore(at);
            Vec2 a = this.corners.get(corner);
            Vec2 b = this.corners.get(corner + 1);
            double length = Math.max(1e-9, this.reached[corner + 1] - this.reached[corner]);
            return new double[] {(b.x() - a.x()) / length, (b.y() - a.y()) / length};
        }

        private int cornerBefore(double at) {
            int corner = 0;
            while (corner < this.reached.length - 2 && this.reached[corner + 1] < at) {
                corner++;
            }
            return corner;
        }

        /** An arrowhead {@code at} of it that points the way it runs, reaching {@code out} to each side. */
        Path2D.Double arrow(double at, double out) {
            int corner = this.cornerBefore(at);
            double[] step = this.step(at);
            Vec2 from = this.corners.get(corner);
            double x = from.x() + step[0] * (at - this.reached[corner]);
            double y = from.y() + step[1] * (at - this.reached[corner]);
            double back = -ARROW_LONG / 2;
            double[][] plan = {{back, -out}, {back + ARROW_THICK, -out}, {-back + ARROW_THICK / 2, 0}, {back + ARROW_THICK, out},
                {back, out}, {-back - ARROW_THICK / 2, 0}};
            double[][] corners = new double[plan.length][];
            for (int i = 0; i < plan.length; i++) {
                corners[i] = new double[] {x + step[0] * plan[i][0] - step[1] * plan[i][1], y + step[1] * plan[i][0] + step[0] * plan[i][1]};
            }
            return FlatShapes.polygon(corners);
        }

        /** A band from {@code begins} to {@code ends} of it, {@code out} to its side, {@code half} wide each way by how far along the band it is. */
        Path2D.Double band(double begins, double ends, double out, DoubleUnaryOperator half) {
            int joints = Math.max(2, (int) Math.ceil((ends - begins) / JOINT));
            double[][] middle = new double[joints + 1][];
            int corner = 0;
            for (int i = 0; i <= joints; i++) {
                double at = begins + (ends - begins) * i / joints;
                while (corner < this.reached.length - 2 && this.reached[corner + 1] < at) {
                    corner++;
                }
                Vec2 a = this.corners.get(corner);
                Vec2 b = this.corners.get(corner + 1);
                double length = Math.max(1e-9, this.reached[corner + 1] - this.reached[corner]);
                double share = (at - this.reached[corner]) / length;
                double aside = out / length;
                middle[i] = new double[] {a.x() + (b.x() - a.x()) * share - (b.y() - a.y()) * aside, a.y() + (b.y() - a.y()) * share + (b.x() - a.x()) * aside};
            }
            return BoltShapes.band(middle, share -> half.applyAsDouble(share * (ends - begins)) * this.cell);
        }
    }
}
