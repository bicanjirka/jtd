package td.ui.place;

import td.path.Vec2;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.BasicStroke;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** The uneven, soft-edged shapes earth, moss and water lie in. */
final class SoftShapes {

    /** In cells: how large a leaf of a thicket is at its edge; and how square a thicket is, from 2, an oval. */
    private static final double LEAF = 0.22;
    private static final double SQUARE = 3;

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

    /** The ground within {@code wide} / 2 of any of {@code lines}, as one shape. */
    static Shape strip(List<List<Vec2>> lines, double wide) {
        Path2D.Double all = new Path2D.Double();
        for (List<Vec2> line : lines) {
            all.moveTo(line.getFirst().x(), line.getFirst().y());
            line.forEach(at -> all.lineTo(at.x(), at.y()));
        }
        return new BasicStroke((float) wide, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(all);
    }
}
