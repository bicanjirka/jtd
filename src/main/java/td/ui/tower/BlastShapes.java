package td.ui.tower;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Shape;
import java.awt.geom.Path2D;

/** The outlines a blast's flat masses are cut from, and the way of what it throws, each round the blast's ground point. */
final class BlastShapes {

    /** How far out two lobes meet, against how high a lobe is. */
    private static final double VALLEY = 0.35;
    /** How much the lobes of a flattened heap are spread toward its sides, where a ring seen from above would crowd them. */
    private static final double SPREAD = 0.14;
    private static final int STREAK_STEPS = 8;

    private BlastShapes() {
    }

    /**
     * A heap {@code radius} wide and {@code flat} times as deep, its edge {@code lobes} lobes about {@code high}, wide ones
     * standing further out than narrow ones, that swell and sink in turn as {@code boiled} goes on. {@code kind} tells one
     * heap's lobes from another's.
     */
    static Path2D.Double heap(double radius, double high, double flat, int lobes, double boiled, int kind) {
        double boil = boiled + kind;
        double[] wide = new double[lobes];
        double all = 0;
        for (int i = 0; i < lobes; i++) {
            wide[i] = 0.5 + Noise.of(kind, i);
            all += wide[i];
        }
        Path2D.Double p = new Path2D.Double();
        double from = kind;
        double[] start = onEdge(radius, high * VALLEY, from, flat);
        p.moveTo(start[0], start[1]);
        for (int i = 0; i < lobes; i++) {
            double across = wide[i] / all * Math.PI * 2;
            double swell = high * (0.3 + wide[i] + 0.2 * Math.sin(boil + i * 2.3));
            double[] out = onEdge(radius, swell, from + across * 0.2, flat);
            double[] back = onEdge(radius, swell, from + across * 0.8, flat);
            from += across;
            double[] valley = onEdge(radius, high * VALLEY, from, flat);
            p.curveTo(out[0], out[1], back[0], back[1], valley[0], valley[1]);
        }
        p.closePath();
        return p;
    }

    /** {@code outer} with {@code inner} cut out of it. */
    static Path2D.Double ring(Path2D.Double outer, Shape inner) {
        outer.setWindingRule(Path2D.WIND_EVEN_ODD);
        outer.append(inner, false);
        return outer;
    }

    /** A smooth closed outline through {@code points}. */
    static Path2D.Double smooth(double[][] points) {
        int n = points.length;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(points[0][0], points[0][1]);
        for (int i = 0; i < n; i++) {
            double[] before = points[(i + n - 1) % n];
            double[] a = points[i];
            double[] b = points[(i + 1) % n];
            double[] after = points[(i + 2) % n];
            p.curveTo(a[0] + (b[0] - before[0]) / 6, a[1] + (b[1] - before[1]) / 6, b[0] - (after[0] - a[0]) / 6,
                    b[1] - (after[1] - a[1]) / 6, b[0], b[1]);
        }
        p.closePath();
        return p;
    }

    /**
     * A drop round {@code x, y}, {@code r} wide, drawn out to a point at {@code tipX, tipY}: a tongue of flame, or a gob in
     * flight and its tail.
     */
    static Path2D.Double drop(double x, double y, double tipX, double tipY, double r) {
        double dx = tipX - x;
        double dy = tipY - y;
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        double nx = -dy / length * r;
        double ny = dx / length * r;
        double bx = -dx / length * r;
        double by = -dy / length * r;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x + bx, y + by);
        p.curveTo(x + bx + nx * 0.9, y + by + ny * 0.9, x + nx * 1.15 - bx * 0.4, y + ny * 1.15 - by * 0.4,
                x + nx * 0.55 + dx * 0.5, y + ny * 0.55 + dy * 0.5);
        p.quadTo(x + nx * 0.1 + dx * 0.75, y + ny * 0.1 + dy * 0.75, tipX, tipY);
        p.quadTo(x - nx * 0.4 + dx * 0.7, y - ny * 0.4 + dy * 0.7, x - nx * 0.7 + dx * 0.45, y - ny * 0.7 + dy * 0.45);
        p.curveTo(x - nx * 1.15 - bx * 0.4, y - ny * 1.15 - by * 0.4, x + bx - nx * 0.9, y + by - ny * 0.9, x + bx, y + by);
        p.closePath();
        return p;
    }

    /**
     * Three tongues of flame from one foot at {@code x, y}, the middle one {@code tall} and {@code lean} over at its tip, its
     * neighbours about {@code split} as tall, each licking in its own beat of {@code lick}.
     */
    static Path2D.Double tongues(double x, double y, double wide, double tall, double lean, double lick, double split) {
        double tip = lean + wide * 0.4 * Math.sin(lick * 0.6);
        double middle = tall * (0.92 + 0.08 * Math.sin(lick));
        double left = tall * (split + 0.1 * Math.sin(lick * 1.3 + 1));
        double right = tall * (0.95 - split * 0.6 + 0.1 * Math.sin(lick * 1.1 + 3));
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x - wide * 0.95, y - tall * 0.06);
        p.curveTo(x - wide * 1.15, y - left * 0.45, x - wide * 0.7, y - left * 0.6, x - wide * 0.85 + tip * 0.4, y - left);
        p.curveTo(x - wide * 0.45 + tip * 0.3, y - left * 0.85, x - wide * 0.32 + tip * 0.15, y - left * 0.6, x - wide * 0.3 + tip * 0.15, y - left * 0.5);
        p.curveTo(x - wide * 0.35 + tip * 0.2, y - middle * 0.65, x + wide * 0.1 + tip * 0.5, y - middle * 0.75, x + tip, y - middle);
        p.curveTo(x + wide * 0.45 + tip * 0.6, y - middle * 0.7, x + wide * 0.42 + tip * 0.35, y - middle * 0.5, x + wide * 0.36 + tip * 0.2, y - right * 0.5);
        p.curveTo(x + wide * 0.5 + tip * 0.3, y - right * 0.65, x + wide * 0.65 + tip * 0.45, y - right * 0.8, x + wide * 0.75 + tip * 0.6, y - right);
        p.curveTo(x + wide * 0.95 + tip * 0.3, y - right * 0.6, x + wide * 1.15, y - right * 0.4, x + wide * 0.95, y - tall * 0.06);
        p.curveTo(x + wide * 0.8, y + wide * 0.42, x - wide * 0.8, y + wide * 0.42, x - wide * 0.95, y - tall * 0.06);
        p.closePath();
        return p;
    }

    /** A curved sliver of light lying {@code r} out, from angle {@code from} on {@code across} radians, {@code wide} in its middle. */
    static Path2D.Double streak(double r, double from, double across, double wide) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i <= STREAK_STEPS; i++) {
            double[] at = at(from + across * i / STREAK_STEPS, r);
            FlatShapes.to(p, at[0], at[1]);
        }
        for (int i = STREAK_STEPS - 1; i > 0; i--) {
            double[] at = at(from + across * i / STREAK_STEPS, r - wide * Math.sin(Math.PI * i / STREAK_STEPS));
            p.lineTo(at[0], at[1]);
        }
        p.closePath();
        return p;
    }

    static double[] at(double angle, double out) {
        return new double[] {Math.cos(angle) * out, Math.sin(angle) * out};
    }

    /** {@code out} along {@code angle} and {@code aside} of it. */
    static double[] beside(double angle, double out, double aside) {
        return new double[] {Math.cos(angle) * out - Math.sin(angle) * aside, Math.sin(angle) * out + Math.cos(angle) * aside};
    }

    /** Where what is thrown {@code far} out at {@code angle}, {@code high} at most, is at {@code k} of its flight. */
    static double[] thrown(double angle, double far, double high, double k) {
        return thrown(angle, far, high, k, 1);
    }

    /** The same over ground seen {@code flat} times as deep as it is wide. */
    static double[] thrown(double angle, double far, double high, double k, double flat) {
        double out = far * (1 - Math.pow(1 - k, 1.5));
        return new double[] {Math.cos(angle) * out, Math.sin(angle) * out * flat - 4 * high * k * (1 - k)};
    }

    private static double[] onEdge(double radius, double out, double round, double flat) {
        double angle = round + SPREAD * 2 * (1 - flat) * Math.sin(2 * round);
        return new double[] {Math.cos(angle) * (radius + out), Math.sin(angle) * (radius * flat + out * (0.5 + 0.5 * flat))};
    }
}
