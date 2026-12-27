package td.ui.enemy;

import td.ui.paint.Easing;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** The flat shapes bosses' auras are cut from; those of one tone are gathered in one path and filled at once. */
final class AuraShapes {

    /** A turn that spreads what is laid over a disc evenly. */
    private static final double GOLDEN = 2.399963;

    private AuraShapes() {
    }

    static Path2D.Double path() {
        return new Path2D.Double(Path2D.WIND_NON_ZERO);
    }

    static void fill(Graphics2D g2, Color color, double alpha, Shape shape) {
        if (alpha > 0.004) {
            g2.setColor(EnemyEffects.faded(color, Math.min(1, alpha)));
            g2.fill(shape);
        }
    }

    /** The point {@code far} from ({@code x, y}) along {@code angle}. */
    static double[] round(double x, double y, double angle, double far) {
        return new double[] {x + Math.cos(angle) * far, y + Math.sin(angle) * far};
    }

    /** How far out the {@code i}th of {@code n} lies that are spread evenly over a disc {@code reach} wide. */
    static double spreadFar(int i, int n, double reach) {
        return reach * Math.sqrt((i + 0.5) / n);
    }

    /** The place of the {@code i}th of them round ({@code x, y}). */
    static double[] spread(double x, double y, int i, int n, double reach) {
        return round(x, y, i * GOLDEN, spreadFar(i, n, reach));
    }

    /** When a front that slows as it runs, {@code reach} far at 1, comes by what lies {@code far} out. */
    static double passes(double far, double reach) {
        return 1 - Math.sqrt(Math.max(0, 1 - far / reach));
    }

    /** How strongly shows what is thrown out until {@code t} is 1: whole for the first half, then fading. */
    static double ends(double t) {
        return Math.clamp((1 - t) * 2.2, 0, 1);
    }

    /** Adds the polygon through {@code corners}. */
    static void add(Path2D into, double[]... corners) {
        into.moveTo(corners[0][0], corners[0][1]);
        for (int i = 1; i < corners.length; i++) {
            into.lineTo(corners[i][0], corners[i][1]);
        }
        into.closePath();
    }

    /** Adds a kite along {@code angle} from {@code from} to {@code to} out, widest, {@code wide} across, {@code at} of the way. */
    static void addKite(Path2D into, double x, double y, double angle, double from, double to, double wide, double at) {
        double[] middle = round(x, y, angle, from + (to - from) * at);
        double nx = -Math.sin(angle) * wide / 2;
        double ny = Math.cos(angle) * wide / 2;
        add(into, round(x, y, angle, from), new double[] {middle[0] + nx, middle[1] + ny}, round(x, y, angle, to),
                new double[] {middle[0] - nx, middle[1] - ny});
    }

    static void addDisc(Path2D into, double x, double y, double r) {
        if (r > 0) {
            into.append(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2), false);
        }
    }

    /** Adds a leaf from its stalk at ({@code x, y}) along {@code angle}, {@code bend} of its length hooked to the side. */
    static void addLeaf(Path2D into, double x, double y, double angle, double length, double wide, double bend) {
        double[] tip = round(x, y, angle, length);
        double[] middle = round(x, y, angle, length * 0.42);
        double nx = -Math.sin(angle);
        double ny = Math.cos(angle);
        tip[0] += nx * bend * length;
        tip[1] += ny * bend * length;
        into.moveTo(x, y);
        into.quadTo(middle[0] + nx * wide, middle[1] + ny * wide, tip[0], tip[1]);
        into.quadTo(middle[0] - nx * wide, middle[1] - ny * wide, x, y);
        into.closePath();
    }

    /** Adds a flame round its heart at ({@code x, y}), {@code r} wide, its tip leaning {@code lean} of that aside. */
    static void addFlame(Path2D into, double x, double y, double r, double lean) {
        into.moveTo(x + lean * r, y - r * 2.1);
        into.curveTo(x + r * 0.5, y - r * 1.1, x + r * 1.2, y - r * 0.2, x + r * 0.8, y + r * 0.5);
        into.curveTo(x + r * 0.5, y + r * 1.1, x - r * 0.5, y + r * 1.1, x - r * 0.8, y + r * 0.5);
        into.curveTo(x - r * 1.2, y - r * 0.2, x - r * 0.3, y - r * 0.9, x + lean * r, y - r * 2.1);
        into.closePath();
    }

    /** Adds a small fire on ({@code x, y}), {@code r} wide at its foot: a tall tongue bent {@code lean} of that aside and a short one beside it. */
    static void addTongues(Path2D into, double x, double y, double r, double lean) {
        double tip = x + lean * r;
        into.moveTo(tip, y - r * 2.9);
        into.curveTo(tip - r * 0.05, y - r * 1.9, x + r * 0.55, y - r * 1.6, x + r * 0.42, y - r * 0.85);
        into.curveTo(x + r * 0.62, y - r * 1.05, x + r * 0.8, y - r * 1.3, x + r * (0.85 + 0.35 * lean), y - r * 1.75);
        into.curveTo(x + r * 1.05, y - r * 1.1, x + r * 1.1, y - r * 0.4, x + r * 0.85, y + r * 0.35);
        into.curveTo(x + r * 0.55, y + r, x - r * 0.55, y + r, x - r * 0.85, y + r * 0.35);
        into.curveTo(x - r * 1.15, y - r * 0.7, x - r * 0.35, y - r * 1.3, tip, y - r * 2.9);
        into.closePath();
    }

    /** The corners of a block round ({@code x, y}), {@code along} and {@code across} half its sides, turned by {@code turn}. */
    static double[][] block(double x, double y, double along, double across, double turn) {
        double cx = Math.cos(turn) * along;
        double cy = Math.sin(turn) * along;
        double sx = -Math.sin(turn) * across;
        double sy = Math.cos(turn) * across;
        return new double[][] {{x - cx - sx, y - cy - sy}, {x + cx - sx, y + cy - sy}, {x + cx + sx, y + cy + sy}, {x - cx + sx, y - cy + sy}};
    }

    /** The corners of a broken stone about {@code r} wide. */
    static double[][] stone(double x, double y, double r, double turn, int seed) {
        double[][] corners = new double[6][];
        for (int k = 0; k < corners.length; k++) {
            corners[k] = round(x, y, turn + (k + 0.5 * Noise.of(seed * 7 + k)) * EnemyEffects.TAU / corners.length, r * (0.72 + 0.42 * Noise.of(seed * 5 + k)));
        }
        return corners;
    }

    static double[][] hexagon(double x, double y, double r, double turn) {
        double[][] corners = new double[6][];
        for (int k = 0; k < corners.length; k++) {
            corners[k] = round(x, y, turn + k * EnemyEffects.TAU / corners.length, r);
        }
        return corners;
    }

    /** The corners of a stretch of a wall that runs round ({@code x, y}), from {@code in} to {@code out} and between two angles. */
    static double[][] arc(double x, double y, double in, double out, double from, double to) {
        int steps = Math.max(1, (int) Math.ceil((to - from) / 0.16));
        double[][] corners = new double[(steps + 1) * 2][];
        for (int k = 0; k <= steps; k++) {
            double angle = from + (to - from) * k / steps;
            corners[k] = round(x, y, angle, out);
            corners[corners.length - 1 - k] = round(x, y, angle, in);
        }
        return corners;
    }

    /** Adds a sickle {@code r} out, {@code half} an angle to each side of {@code middle}, {@code thick} in its middle and ending in points. */
    static void addSickle(Path2D into, double x, double y, double r, double middle, double half, double thick) {
        int steps = 8;
        double[][] corners = new double[steps * 2][];
        for (int k = 0; k <= steps; k++) {
            double angle = middle - half + 2 * half * k / steps;
            corners[k] = round(x, y, angle, r);
            if (k > 0 && k < steps) {
                corners[corners.length - k] = round(x, y, angle, r - thick * Math.sin(Math.PI * k / steps));
            }
        }
        add(into, corners);
    }

    /** A line that wanders {@code sway} of its length to either side, in {@code count} joints from {@code root} along {@code angle}. */
    static double[][] jagged(double[] root, double angle, double length, int seed, int count, double sway) {
        double[][] joints = new double[count][];
        for (int k = 0; k < count; k++) {
            double along = length * (k + (k == 0 || k == count - 1 ? 0 : 0.5 * Noise.of(seed * 7 + k + 3) - 0.25)) / (count - 1);
            double aside = k == 0 ? 0 : (k % 2 == 0 ? 1 : -1) * (0.35 + 0.65 * Noise.of(seed * 11 + k)) * length * sway;
            joints[k] = new double[] {root[0] + Math.cos(angle) * along - Math.sin(angle) * aside,
                root[1] + Math.sin(angle) * along + Math.cos(angle) * aside};
        }
        return joints;
    }

    /** A pool about {@code r} wide, its edge round. */
    static void addPool(Path2D into, double x, double y, double r, int seed) {
        int n = 9;
        double[][] on = new double[n][];
        for (int i = 0; i < n; i++) {
            on[i] = round(x, y, i * EnemyEffects.TAU / n, r * (0.78 + 0.44 * Noise.of(i * 3 + seed)));
        }
        into.moveTo((on[n - 1][0] + on[0][0]) / 2, (on[n - 1][1] + on[0][1]) / 2);
        for (int i = 0; i < n; i++) {
            double[] next = on[(i + 1) % n];
            into.quadTo(on[i][0], on[i][1], (on[i][0] + next[0]) / 2, (on[i][1] + next[1]) / 2);
        }
        into.closePath();
    }

    /** A star of {@code points} tips {@code r} out, {@code waist} of that between them. */
    static Path2D.Double star(double x, double y, double r, double turn, int points, double waist) {
        double[][] corners = new double[points * 2][];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = round(x, y, turn + i * Math.PI / points, i % 2 == 0 ? r * (0.75 + 0.25 * Noise.of(i + 5)) : r * waist);
        }
        Path2D.Double path = path();
        add(path, corners);
        return path;
    }

    /** How far out something is that is thrown {@code reach} far, its landing share {@code i}'s own. */
    static double thrown(double reach, int i, double t) {
        return reach * Easing.out(t) * (0.62 + 0.38 * Noise.of(i + 6));
    }
}
