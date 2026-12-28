package td.ui.place;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** The uneven, soft-edged shapes earth, moss and water lie in. */
final class SoftShapes {

    /** In cells: how large a leaf of a thicket is at its edge; and how square a thicket is, from 2, an oval. */
    private static final double LEAF = 0.22;
    private static final double SQUARE = 3;
    /** In cells: how far the corners and sides of a plot are off. */
    private static final double PLOT_UNEVEN = 0.16;

    private SoftShapes() {
    }

    /** A mass round {@code x, y} that reaches {@code wide} and {@code tall} to its sides, its edge uneven by the share {@code rough}. */
    static Path2D.Double mass(double x, double y, double wide, double tall, double rough, int seed) {
        double[][] rim = new double[9][];
        for (int i = 0; i < rim.length; i++) {
            double angle = 2 * Math.PI * (i + 0.4 * (Noise.of(seed, i + 40) - 0.5)) / rim.length;
            double out = 1 - rough + 2 * rough * Noise.of(seed, i);
            rim[i] = new double[] {x + Math.cos(angle) * wide * out, y + Math.sin(angle) * tall * out};
        }
        return FlatShapes.smooth(rim);
    }

    /** A plot of ground people have marked off round {@code x, y}, {@code wide} by {@code tall}: four sides, none quite straight, and soft corners. */
    static Path2D.Double plot(double x, double y, double wide, double tall, int seed) {
        double[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        double[][] cut = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            cut[i] = new double[] {x + corners[i][0] * wide / 2 + PLOT_UNEVEN * (Noise.of(seed, i) - 0.5), y + corners[i][1] * tall / 2 + PLOT_UNEVEN * (Noise.of(seed, i + 4) - 0.5)};
        }
        double round = 0.13 * Math.min(wide, tall);
        Path2D.Double plot = new Path2D.Double();
        for (int i = 0; i < cut.length; i++) {
            double[] corner = cut[i];
            double[] before = toward(corner, cut[(i + cut.length - 1) % cut.length], round);
            double[] next = cut[(i + 1) % cut.length];
            double[] after = toward(corner, next, round);
            if (i == 0) {
                plot.moveTo(before[0], before[1]);
            }
            plot.quadTo(corner[0], corner[1], after[0], after[1]);
            double[] end = toward(next, corner, round);
            double aside = PLOT_UNEVEN * (Noise.of(seed, i + 8) - 0.5) / Math.max(1e-6, Math.hypot(end[0] - after[0], end[1] - after[1]));
            plot.quadTo((after[0] + end[0]) / 2 - (end[1] - after[1]) * aside, (after[1] + end[1]) / 2 + (end[0] - after[0]) * aside, end[0], end[1]);
        }
        plot.closePath();
        return plot;
    }

    /** The point {@code far} from {@code from} on the way to {@code to}. */
    private static double[] toward(double[] from, double[] to, double far) {
        double share = far / Math.max(1e-6, Math.hypot(to[0] - from[0], to[1] - from[1]));
        return new double[] {from[0] + (to[0] - from[0]) * share, from[1] + (to[1] - from[1]) * share};
    }

    /** A band from {@code x0} to {@code x1} along {@code y}, {@code thick} in its middle, that thins out to both ends and bows down by {@code bow}. */
    static Path2D.Double band(double x0, double x1, double y, double thick, double bow) {
        double held = 0.22 * (x1 - x0);
        Path2D.Double band = new Path2D.Double();
        band.moveTo(x0, y);
        band.curveTo(x0 + held, y + bow - thick * 0.67, x1 - held, y + bow - thick * 0.67, x1, y);
        band.curveTo(x1 - held, y + bow + thick * 0.67, x0 + held, y + bow + thick * 0.67, x0, y);
        band.closePath();
        return band;
    }

    /** An oval round {@code x, y} that reaches {@code wide} and {@code tall} to its sides. */
    static Ellipse2D.Double oval(double x, double y, double wide, double tall) {
        return new Ellipse2D.Double(x - wide, y - tall, 2 * wide, 2 * tall);
    }

    /** Three blades of grass from {@code x, foot} up, the middle one {@code tall}. */
    static List<Shape> tuft(double x, double foot, double tall) {
        List<Shape> blades = new ArrayList<>();
        for (int side = -1; side <= 1; side++) {
            blades.add(FlatShapes.sliver(x + side * 0.05, foot, x + side * 0.22 * tall / 0.3, foot - tall * (1 - 0.25 * Math.abs(side)), 0.06));
        }
        return blades;
    }

    /** A tangle round {@code x, y} that reaches {@code wide} and {@code tall} to its sides, leaves of all sizes standing out of its edge. */
    static Path2D.Double thicket(double x, double y, double wide, double tall, int seed) {
        int leaves = (int) Math.round(4 * (wide + tall) / LEAF);
        double[][] roots = new double[leaves + 1][];
        for (int i = 0; i <= leaves; i++) {
            double angle = 2 * Math.PI * (i % leaves + 0.5 * (Noise.of(seed, i % leaves + 90) - 0.5)) / leaves;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double swell = 0.85 + 0.3 * Noise.of(seed, i % leaves / 3 + 140);
            double out = swell / Math.pow(Math.pow(Math.abs(cos), SQUARE) + Math.pow(Math.abs(sin), SQUARE), 1 / SQUARE);
            roots[i] = new double[] {x + cos * wide * out, y + sin * tall * out};
        }
        Path2D.Double edge = new Path2D.Double();
        edge.moveTo(roots[0][0], roots[0][1]);
        for (int i = 0; i < leaves; i++) {
            double[] a = roots[i];
            double[] b = roots[i + 1];
            double alongX = b[0] - a[0];
            double alongY = b[1] - a[1];
            double length = Math.max(1e-6, Math.hypot(alongX, alongY));
            double out = LEAF * (0.15 + 0.85 * Noise.of(seed, i)) / length;
            double lean = 0.2 + 0.6 * Noise.of(seed, i + 40);
            double tipX = a[0] + alongX * lean + alongY * out;
            double tipY = a[1] + alongY * lean - alongX * out;
            edge.quadTo(a[0] + alongY * out * 0.6, a[1] - alongX * out * 0.6, tipX, tipY);
            edge.quadTo(b[0] + alongY * out * 0.4, b[1] - alongX * out * 0.4, b[0], b[1]);
        }
        edge.closePath();
        return edge;
    }
}
