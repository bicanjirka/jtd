package td.ui.tower;

import td.ui.paint.FlatShapes;

import java.awt.geom.Path2D;
import java.util.function.DoubleUnaryOperator;

/** Lightning cut out flat: a jagged band through its joints, as broad at each as asked. */
final class BoltShapes {

    /** A joint is drawn out to a corner, but no further than this many of the band's widths. */
    private static final double LONGEST_CORNER = 1.8;

    private BoltShapes() {
    }

    /** A band through {@code joints}, {@code half} wide to each side by how far along them it is, 0 to 1. */
    static Path2D.Double band(double[][] joints, DoubleUnaryOperator half) {
        int last = joints.length - 1;
        double[][] back = new double[last + 1][];
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i <= last; i++) {
            double[] in = step(joints[Math.max(0, i - 1)], joints[Math.max(1, i)]);
            double[] out = step(joints[Math.min(last - 1, i)], joints[Math.min(last, i + 1)]);
            double x = -in[1] - out[1];
            double y = in[0] + out[0];
            // Two unit steps add up to less the sharper the corner between them.
            double across = Math.max(1e-6, Math.hypot(x, y));
            double wide = half.applyAsDouble((double) i / last) * Math.min(2 / across, LONGEST_CORNER) / across;
            FlatShapes.to(p, joints[i][0] + x * wide, joints[i][1] + y * wide);
            back[i] = new double[] {joints[i][0] - x * wide, joints[i][1] - y * wide};
        }
        for (int i = last; i >= 0; i--) {
            p.lineTo(back[i][0], back[i][1]);
        }
        p.closePath();
        return p;
    }

    private static double[] step(double[] from, double[] to) {
        double dx = to[0] - from[0];
        double dy = to[1] - from[1];
        double length = Math.max(1e-9, Math.hypot(dx, dy));
        return new double[] {dx / length, dy / length};
    }
}
