package td.ui.board;

import td.ui.paint.Noise;
import td.util.ThreadConfined;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The floor a breach shatters, round its middle in board pixels, the same for the same seed: shards between cracks that
 * run from the middle to the true radius, broken across at uneven depths. The outer ones stay as the hole's jagged rim.
 *
 * @param hole  what opens once every shard but the rim's has dropped
 * @param wall  the hole below the lit top of its far wall
 * @param deep  the hole below that wall
 * @param teeth slabs hanging from the hole's far rim, down its wall
 */
record BreachCrust(List<Shard> shards, Path2D.Double hole, Shape wall, Shape deep, Shape teeth) {

    private static final int RAYS = 13;
    private static final double RAY_JITTER = 0.36;
    /** Where a ray bends, how many times on its way out, and how far aside, as a share of the radius. */
    private static final int BENDS = 7;
    private static final double BEND = 0.026;
    /** How deep a sector breaks across, from the middle out: each break's least depth and how much deeper it may lie. */
    private static final double[][] BREAKS = {{0.12, 0.2}, {0.4, 0.22}, {0.68, 0.14}};
    /** The share of the sectors that break across once less, so a long shard points at the middle. */
    private static final double LONG = 0.4;
    /** How unevenly a break meets the rays beside it. */
    private static final double SLANT = 0.13;
    /** How far in from the true radius the floor stays whole between two rays' tips, and how wide the rim is at least. */
    private static final double WHOLE = 0.26;
    private static final double RIM_WIDE = 0.05;
    /** The share of the outer shards split along their length. */
    private static final double SPLIT = 0.8;
    /** Shares of the radius: how far down the far wall its lit top ends, and the wall itself. */
    private static final double LIT = 0.24;
    private static final double WALL = 0.4;
    private static final int TEETH = 22;
    private static final double TOOTH_LONG = 0.34;

    /**
     * One shard: its corners, the middle of them, how far out that lies as a share of the radius, which corner lies
     * furthest out and which furthest from that, whether it is the rim's, and a number of its own from 0 to 1.
     */
    record Shard(double[][] corners, double x, double y, double out, int root, int tip, boolean rim, double luck) {

        static Shard of(List<double[]> corners, double radius, boolean rim, double luck) {
            double x = 0;
            double y = 0;
            int root = 0;
            for (int i = 0; i < corners.size(); i++) {
                double[] corner = corners.get(i);
                x += corner[0] / corners.size();
                y += corner[1] / corners.size();
                if (Math.hypot(corner[0], corner[1]) > Math.hypot(corners.get(root)[0], corners.get(root)[1])) {
                    root = i;
                }
            }
            int tip = 0;
            for (int i = 0; i < corners.size(); i++) {
                if (apart(corners, root, i) > apart(corners, root, tip)) {
                    tip = i;
                }
            }
            return new Shard(corners.toArray(double[][]::new), x, y, Math.hypot(x, y) / radius, root, tip, rim, luck);
        }

        private static double apart(List<double[]> corners, int one, int other) {
            return Math.hypot(corners.get(one)[0] - corners.get(other)[0], corners.get(one)[1] - corners.get(other)[1]);
        }
    }

    static BreachCrust of(int seed, double radius) {
        Scatter random = new Scatter(seed);
        double turn = random.between(0, 2 * Math.PI);
        List<Ray> rays = new ArrayList<>(RAYS);
        for (int k = 0; k < RAYS; k++) {
            rays.add(Ray.of(turn + (k + random.between(-RAY_JITTER, RAY_JITTER)) * 2 * Math.PI / RAYS, radius, random));
        }
        List<Shard> shards = new ArrayList<>();
        Path2D.Double hole = new Path2D.Double();
        for (int k = 0; k < RAYS; k++) {
            Ray left = rays.get(k);
            Ray right = rays.get((k + 1) % RAYS);
            Ray middle = left.between(right, random);
            double innerLeft = 0;
            double innerRight = 0;
            double inner = 0;
            for (int band = random.between(0, 1) < LONG ? 1 : 0; band <= BREAKS.length; band++) {
                boolean rim = band == BREAKS.length;
                double depth = rim ? 1 : BREAKS[band][0] + random.between(0, BREAKS[band][1]);
                double outerLeft = rim ? 1 : depth + random.between(-SLANT, SLANT) * depth;
                double outerRight = rim ? 1 : depth + random.between(-SLANT, SLANT) * depth;
                double whole = rim ? Math.max(1 - random.between(WHOLE / 2, WHOLE), Math.max(inner, Math.max(innerLeft, innerRight)) + RIM_WIDE) : (outerLeft + outerRight) / 2 + random.between(-SLANT, SLANT) / 2 * depth;
                if (band >= 2 && random.between(0, 1) < SPLIT) {
                    shards.add(Shard.of(corners(left, innerLeft, outerLeft, middle, inner, whole), radius, rim, random.between(0, 1)));
                    shards.add(Shard.of(corners(middle, inner, whole, right, innerRight, outerRight), radius, rim, random.between(0, 1)));
                } else {
                    List<double[]> corners = corners(left, innerLeft, outerLeft, right, innerRight, outerRight);
                    corners.add(left.bendsWithin(innerLeft, outerLeft) + 2, middle.at(whole));
                    if (inner > 0) {
                        corners.add(middle.at(inner));
                    }
                    shards.add(Shard.of(corners, radius, rim, random.between(0, 1)));
                }
                if (band == BREAKS.length - 1) {
                    through(hole, left.at(outerLeft), middle.at(whole), right.at(outerRight));
                }
                innerLeft = outerLeft;
                innerRight = outerRight;
                inner = whole;
            }
        }
        hole.closePath();
        return new BreachCrust(List.copyOf(shards), hole, within(hole, lowered(hole, LIT * radius)),
                within(hole, lowered(hole, WALL * radius)), within(hole, teeth(radius, random)));
    }

    private static Shape lowered(Shape hole, double down) {
        return AffineTransform.getTranslateInstance(0, down).createTransformedShape(hole);
    }

    private static Shape within(Shape hole, Shape shape) {
        Area within = new Area(shape);
        within.intersect(new Area(hole));
        return within;
    }

    private static void through(Path2D.Double line, double[]... points) {
        for (double[] point : points) {
            if (line.getCurrentPoint() == null) {
                line.moveTo(point[0], point[1]);
            } else {
                line.lineTo(point[0], point[1]);
            }
        }
    }

    static Path2D.Double outline(double[][] corners) {
        Path2D.Double outline = new Path2D.Double();
        outline.moveTo(corners[0][0], corners[0][1]);
        for (int i = 1; i < corners.length; i++) {
            outline.lineTo(corners[i][0], corners[i][1]);
        }
        outline.closePath();
        return outline;
    }

    /** Out along {@code left}, across, and back in along {@code right}, each between two depths. */
    private static List<double[]> corners(Ray left, double leftFrom, double leftTo, Ray right, double rightFrom, double rightTo) {
        List<double[]> corners = new ArrayList<>();
        corners.add(left.at(leftFrom));
        for (int i = 1; i < BENDS; i++) {
            if (left.isWithin(i, leftFrom, leftTo)) {
                corners.add(left.at((double) i / BENDS));
            }
        }
        corners.add(left.at(leftTo));
        corners.add(right.at(rightTo));
        for (int i = BENDS - 1; i > 0; i--) {
            if (right.isWithin(i, rightFrom, rightTo)) {
                corners.add(right.at((double) i / BENDS));
            }
        }
        if (rightFrom > 0) {
            corners.add(right.at(rightFrom));
        }
        return corners;
    }

    private static Path2D.Double teeth(double radius, Scatter random) {
        Path2D.Double teeth = new Path2D.Double();
        for (int i = 0; i < TEETH; i++) {
            double from = Math.PI * (1 + (double) i / TEETH);
            double to = Math.PI * (1 + (i + random.between(1, 1.7)) / TEETH);
            double at = from + (to - from) * random.between(0.3, 0.7);
            double down = radius * TOOTH_LONG * random.between(0.2, 1) * Math.sqrt(Math.abs(Math.sin(at)));
            teeth.moveTo(radius * Math.cos(from), radius * Math.sin(from));
            teeth.lineTo(0.8 * radius * Math.cos(from), 0.8 * radius * Math.sin(from));
            teeth.lineTo(0.8 * radius * Math.cos(at), 0.8 * radius * Math.sin(at) + down);
            teeth.lineTo(0.8 * radius * Math.cos(to), 0.8 * radius * Math.sin(to));
            teeth.lineTo(radius * Math.cos(to), radius * Math.sin(to));
            teeth.closePath();
        }
        return teeth;
    }

    /** A crack from the middle out: its heading and how far aside it lies at each bend, in board pixels. */
    private record Ray(double angle, double radius, double[] aside) {

        static Ray of(double angle, double radius, Scatter random) {
            double[] aside = new double[BENDS + 1];
            for (int i = 1; i < BENDS; i++) {
                aside[i] = radius * random.between(-BEND, BEND);
            }
            return new Ray(angle, radius, aside);
        }

        Ray between(Ray other, Scatter random) {
            double apart = other.angle - this.angle;
            double way = apart < 0 ? apart + 2 * Math.PI : apart;
            return of(this.angle + way * random.between(0.38, 0.62), this.radius, random);
        }

        /** The point {@code depth} of the way out. */
        double[] at(double depth) {
            double step = depth * BENDS;
            int bend = Math.min(BENDS - 1, (int) step);
            double off = this.aside[bend] + (this.aside[bend + 1] - this.aside[bend]) * (step - bend);
            double out = depth * this.radius;
            return new double[] {out * Math.cos(this.angle) - off * Math.sin(this.angle), out * Math.sin(this.angle) + off * Math.cos(this.angle)};
        }

        boolean isWithin(int bend, double from, double to) {
            double depth = (double) bend / BENDS;
            return depth > from && depth < to;
        }

        int bendsWithin(double from, double to) {
            int within = 0;
            for (int i = 1; i < BENDS; i++) {
                within += this.isWithin(i, from, to) ? 1 : 0;
            }
            return within;
        }
    }

    /** The same numbers for the same seed, one after another. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Scatter {

        private final int seed;
        private int drawn;

        Scatter(int seed) {
            this.seed = seed;
        }

        double between(double low, double high) {
            return low + (high - low) * Noise.of(this.seed, this.drawn++);
        }
    }
}
