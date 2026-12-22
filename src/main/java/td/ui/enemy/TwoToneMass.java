package td.ui.enemy;

import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Bars in two flat tones of their own: one plane along each that lies open to the sky, and the rest. For a matter so dark
 * that the light's own tones would turn it another colour.
 */
final class TwoToneMass {

    /** What looking ahead counts for against looking up, so that a bar on end is open at its front. */
    private static final double AHEAD = 0.3;
    /** The cosine off its side vector within which a face lies opposite it. */
    private static final double OPPOSITE = -0.8;

    private final BeingSketch sketch;
    private final Color open;
    private final Color under;

    TwoToneMass(BeingSketch sketch, Color open, Color under) {
        this.sketch = sketch;
        this.open = open;
        this.under = under;
    }

    /** A bar of five or six faces from {@code from}, {@code wide} round, to {@code to}, {@code narrow} round. */
    TwoToneMass bar(double[] from, double wide, double[] to, double narrow, int sides) {
        return this.hull(List.of(from, to), new double[] {wide, narrow}, sides);
    }

    /** One mass bent through {@code joints}, {@code wide} round at each, with no face where two of its stretches meet. */
    TwoToneMass hull(List<double[]> joints, double[] wide, int sides) {
        int last = joints.size() - 1;
        List<double[]> first = ring(joints, 0, wide[0], sides);
        List<double[]> start = first;
        for (int i = 0; i < last; i++) {
            List<double[]> end = ring(joints, i + 1, wide[i + 1], sides);
            this.walls(joints, i, start, end);
            start = end;
        }
        this.lid(first, between(joints, 0));
        this.lid(start, between(joints, last - 1));
        return this;
    }

    /** The faces from {@code start} to {@code end}, the rings round the {@code i}th joint and the next. */
    private void walls(List<double[]> joints, int i, List<double[]> start, List<double[]> end) {
        double[] side = sideOf(alongAt(joints, i));
        double[] middle = between(joints, i);
        // Its side vector points down or back, so what lies opposite it is open, or else what lies along it.
        boolean over = side[2] + AHEAD * side[0] <= 0;
        int sides = start.size();
        for (int k = 0; k < sides; k++) {
            int next = (k + 1) % sides;
            boolean opposite = Math.cos(EnemyEffects.TAU * (k + 0.5) / sides) < OPPOSITE;
            boolean facing = Math.cos(EnemyEffects.TAU * (k + 0.5) / sides) > -OPPOSITE;
            this.sketch.facet((over ? opposite : facing) ? this.open : this.under, true, middle[0], middle[1], middle[2],
                    List.of(start.get(k), start.get(next), end.get(next), end.get(k)));
        }
    }

    private void lid(List<double[]> ring, double[] inside) {
        this.sketch.facet(this.under, true, inside[0], inside[1], inside[2], ring);
    }

    private static List<double[]> ring(List<double[]> joints, int i, double wide, int sides) {
        double[] along = alongAt(joints, i);
        double[] side = sideOf(along);
        double[] front = {side[1] * along[2] - side[2] * along[1], side[2] * along[0] - side[0] * along[2], side[0] * along[1] - side[1] * along[0]};
        List<double[]> ring = new ArrayList<>(sides);
        for (int k = 0; k < sides; k++) {
            ring.add(round(joints.get(i), side, front, wide, EnemyEffects.TAU * k / sides));
        }
        return ring;
    }

    /** Which way it runs at its {@code i}th joint. */
    private static double[] alongAt(List<double[]> joints, int i) {
        double[] from = joints.get(Math.max(0, i - 1));
        double[] to = joints.get(Math.min(joints.size() - 1, i + 1));
        return unit(to[0] - from[0], to[1] - from[1], to[2] - from[2]);
    }

    private static double[] sideOf(double[] along) {
        return Math.abs(along[1]) < 0.9 ? unit(along[2], 0, -along[0]) : unit(0, along[2], -along[1]);
    }

    private static double[] between(List<double[]> joints, int i) {
        double[] a = joints.get(i);
        double[] b = joints.get(i + 1);
        return new double[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2};
    }

    private static double[] round(double[] at, double[] side, double[] front, double r, double angle) {
        double c = Math.cos(angle) * r;
        double s = Math.sin(angle) * r;
        return new double[] {at[0] + side[0] * c + front[0] * s, at[1] + side[1] * c + front[1] * s, at[2] + side[2] * c + front[2] * s};
    }

    private static double[] unit(double x, double y, double z) {
        double length = Math.max(1e-9, Math.sqrt(x * x + y * y + z * z));
        return new double[] {x / length, y / length, z / length};
    }
}
