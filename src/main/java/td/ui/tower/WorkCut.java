package td.ui.tower;

import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * The masses a flat work is cut from: bars, posts, boxes and toothed rings of straight edges, each face in one of three
 * flat tones. What stands on another mass is laid after it along the way to the eye, so a long bar that wears rings is
 * laid in lengths between them.
 */
final class WorkCut {

    /** How many flat sides a footing, a barrel and every other great mass has. */
    static final int GREAT_SIDES = 8;
    /** How many a small mass has: a pump, a shell, a pad. */
    static final int SMALL_SIDES = 6;

    /** A toothed plate's edge is filled by this many of its outlines, one over another. */
    private static final int EDGE_LAYERS = 3;
    /** How much of its share of the round a tooth takes at its end, and how much wider it is at its root. */
    private static final double TOOTH_SHARE = 0.5;
    private static final double TOOTH_ROOT = 1.25;

    /** How far up a side of a turning bar faces to be its top, and to be a slope beside it. */
    private static final double TOP = 0.9;
    private static final double SLOPE = 0.4;

    private WorkCut() {
    }

    /** The way along a bar, and two ways across it at right angles, each one long. */
    private record Axis(BeingPoint along, BeingPoint across, BeingPoint up) {

        static Axis of(BeingPoint from, BeingPoint to) {
            double x = to.x() - from.x();
            double y = to.y() - from.y();
            double z = to.z() - from.z();
            double length = Math.sqrt(x * x + y * y + z * z);
            BeingPoint along = new BeingPoint(x / length, y / length, z / length);
            double flat = Math.hypot(along.x(), along.y());
            BeingPoint across = flat < 1e-6 ? new BeingPoint(1, 0, 0)
                    : new BeingPoint(-along.y() / flat, along.x() / flat, 0);
            return new Axis(along, across, new BeingPoint(along.y() * across.z() - along.z() * across.y(),
                    along.z() * across.x() - along.x() * across.z(), along.x() * across.y() - along.y() * across.x()));
        }

        /** The point {@code angle} round {@code middle}, {@code r} out from it and {@code ahead} along the bar. */
        double[] round(BeingPoint middle, double r, double angle, double ahead) {
            double c = r * Math.cos(angle);
            double s = r * Math.sin(angle);
            return new double[] {middle.x() + this.across.x() * c + this.up.x() * s + this.along.x() * ahead,
                middle.y() + this.across.y() * c + this.up.y() * s + this.along.y() * ahead,
                middle.z() + this.across.z() * c + this.up.z() * s + this.along.z() * ahead};
        }
    }

    /** The point {@code share} of the way from {@code from} to {@code to}. */
    static BeingPoint between(BeingPoint from, BeingPoint to, double share) {
        return new BeingPoint(from.x() + (to.x() - from.x()) * share, from.y() + (to.y() - from.y()) * share,
                from.z() + (to.z() - from.z()) * share);
    }

    /** A bar of {@code sides} flat sides from {@code from}, {@code r0} wide, to {@code to}, {@code r1} wide, its far end closed. */
    static void bar(BeingSketch b, BeingPoint from, double r0, BeingPoint to, double r1, int sides, Color color) {
        Axis axis = Axis.of(from, to);
        BeingPoint middle = between(from, to, 0.5);
        List<double[]> end = new ArrayList<>(sides);
        for (int i = 0; i < sides; i++) {
            double a = corner(i, sides);
            double c = corner(i + 1, sides);
            end.add(axis.round(to, r1, a, 0));
            b.flatFacet(color, middle, List.of(axis.round(from, r0, a, 0), axis.round(from, r0, c, 0),
                    axis.round(to, r1, c, 0), end.get(i)));
        }
        b.flatFacet(color, middle, end);
    }

    /**
     * A {@link #bar} of a head that turns, closed at both ends: its top always in its light tone and the slopes beside it
     * in its own, so no broad face steps from one tone to another as the head turns or hangs.
     */
    static void steadyBar(BeingSketch b, BeingPoint from, double r0, BeingPoint to, double r1, int sides, Color color) {
        steadySides(b, from, r0, to, r1, sides, color);
        end(b, from, to, r1, sides, color);
        end(b, to, from, r0, sides, color);
    }

    /** The sides alone of a {@link #steadyBar}, for a long mass laid in lengths, whose joints must not show. */
    static void steadySides(BeingSketch b, BeingPoint from, double r0, BeingPoint to, double r1, int sides, Color color) {
        Axis axis = Axis.of(from, to);
        BeingPoint middle = between(from, to, 0.5);
        for (int i = 0; i < sides; i++) {
            double a = corner(i, sides);
            double c = corner(i + 1, sides);
            List<double[]> face = List.of(axis.round(from, r0, a, 0), axis.round(from, r0, c, 0),
                    axis.round(to, r1, c, 0), axis.round(to, r1, a, 0));
            double up = Math.sin((a + c) / 2);
            if (up > TOP) {
                b.litFacet(color, middle, face);
            } else if (up > SLOPE) {
                b.facet(color, true, middle.x(), middle.y(), middle.z(), face);
            } else {
                b.flatFacet(color, middle, face);
            }
        }
    }

    /** The flat face that closes a bar from {@code from} at {@code to}, {@code r} wide. */
    static void end(BeingSketch b, BeingPoint from, BeingPoint to, double r, int sides, Color color) {
        Axis axis = Axis.of(from, to);
        List<double[]> ring = new ArrayList<>(sides);
        for (int i = 0; i < sides; i++) {
            ring.add(axis.round(to, r, corner(i, sides), 0));
        }
        b.flatFacet(color, from, ring);
    }

    /** An upright bar on ({@code x, y}) from {@code z0}, {@code r0} wide, to {@code z1}, {@code r1} wide. */
    static void post(BeingSketch b, double x, double y, double z0, double r0, double z1, double r1, int sides, Color color) {
        bar(b, new BeingPoint(x, y, z0), r0, new BeingPoint(x, y, z1), r1, sides, color);
    }

    /**
     * A flat face over the far end of a bar, {@code r} wide and {@code ahead} past it, in one tone whichever way the bar is
     * turned, so a head does not change its tone as it turns.
     */
    static void cap(BeingSketch b, BeingPoint from, BeingPoint to, double r, double ahead, int sides, Color color) {
        Axis axis = Axis.of(from, to);
        List<double[]> ring = new ArrayList<>(sides);
        for (int i = 0; i < sides; i++) {
            ring.add(axis.round(to, r, corner(i, sides), ahead));
        }
        b.facet(color, true, from.x(), from.y(), from.z(), ring);
    }

    /**
     * A plate round a bar from {@code from} to {@code to}, {@code in} wide and {@code out} wide at each of its blunt
     * {@code teeth}, turned {@code turn} of the way from one tooth to the next, its face in {@code color} whichever way it
     * is turned, its edge under it in {@code edge}. A piece a tooth, so the near side lies over the bar and the far side
     * behind it; the pieces start inside the bar, {@code bar} wide.
     */
    static void toothed(BeingSketch b, BeingPoint from, BeingPoint to, double bar, double in, double out, int teeth,
            double turn, Color color, Color edge) {
        Axis axis = Axis.of(from, to);
        double half = Math.PI / teeth;
        for (int i = 0; i < teeth; i++) {
            double a = 2 * half * (i + turn);
            for (int j = 0; j <= EDGE_LAYERS; j++) {
                BeingPoint at = between(from, to, j / (double) EDGE_LAYERS);
                b.facet(j < EDGE_LAYERS ? edge : color, true, at.x() - axis.along().x(), at.y() - axis.along().y(), at.z() - axis.along().z(),
                        tooth(axis, at, bar, in, out, a, half));
            }
        }
    }

    private static List<double[]> tooth(Axis axis, BeingPoint at, double bar, double in, double out, double a, double half) {
        double end = half * TOOTH_SHARE;
        double root = end * TOOTH_ROOT;
        return List.of(axis.round(at, bar, a - half, 0), axis.round(at, in, a - half, 0), axis.round(at, in, a - root, 0),
                axis.round(at, out, a - end, 0), axis.round(at, out, a + end, 0), axis.round(at, in, a + root, 0),
                axis.round(at, in, a + half, 0), axis.round(at, bar, a + half, 0));
    }

    /** A box round ({@code x, y}) from {@code z0} to {@code z1}, {@code halfX} and {@code halfY} wide each way. */
    static void box(BeingSketch b, double x, double y, double z0, double z1, double halfX, double halfY, Color color) {
        double[][] plan = {{x - halfX, y - halfY}, {x + halfX, y - halfY}, {x + halfX, y + halfY}, {x - halfX, y + halfY}};
        BeingPoint middle = new BeingPoint(x, y, (z0 + z1) / 2);
        List<double[]> top = new ArrayList<>(plan.length);
        for (int i = 0; i < plan.length; i++) {
            double[] p = plan[i];
            double[] q = plan[(i + 1) % plan.length];
            top.add(new double[] {p[0], p[1], z1});
            b.flatFacet(color, middle, List.of(new double[] {p[0], p[1], z0}, new double[] {q[0], q[1], z0},
                    new double[] {q[0], q[1], z1}, top.get(i)));
        }
        b.flatFacet(color, middle, top);
    }

    private static double corner(int i, int sides) {
        return 2 * Math.PI * (i + 0.5) / sides;
    }
}
