package td.ui.enemy;

import td.ui.being.BeingPoint;
import td.ui.being.Bone;
import td.ui.paint.FlatShapes;

import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** The bones a being declares as an x-ray shows them, in pixels round its ground centre. */
final class DeclaredBones {

    /** Measures of a cage, in body radii but for its ribs' bow, a share of the way between two of them. */
    private static final double RIB_APART = 0.23;
    private static final int FEWEST_RIBS = 3;
    private static final int MOST_RIBS = 6;
    private static final double RIB_WIDTH = 0.075;
    private static final double RIB_BOW = 0.45;
    private static final double SPINE_WIDTH = 0.1;
    private static final int KNOB_SIDES = 10;
    private static final double THINNEST_PIXELS = 0.9;

    private final double facing;
    private final double radius;
    /** The flat bones and the skulls, and the holes in them: kept few, for an area is slow to add to. */
    private final Area heads = new Area();
    private final Area holes = new Area();
    /** All the rest, each piece wound the way an area winds, so that where two overlap neither cuts the other. */
    private final Path2D.Double shafts = new Path2D.Double(Path2D.WIND_NON_ZERO);

    private DeclaredBones(double facing, double radius) {
        this.facing = facing;
        this.radius = radius;
    }

    /** {@code bones} of a being {@code hover} up, facing {@code facing}, in pixels of a body radius {@code radius}. */
    static Shape of(List<Bone> bones, double hover, double facing, double radius) {
        DeclaredBones drawn = new DeclaredBones(facing, radius);
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        for (Bone bone : bones) {
            drawn.add(bone.moved(point -> point.turned(cos, sin, hover), 1));
        }
        drawn.heads.subtract(drawn.holes);
        drawn.shafts.append(drawn.heads, false);
        return drawn.shafts;
    }

    private void add(Bone bone) {
        switch (bone) {
            case Bone.Shaft shaft -> this.shaft(this.onScreen(shaft.path()), shaft.from() * this.radius, shaft.to() * this.radius);
            case Bone.Plate plate -> this.heads.add(new Area(FlatShapes.polygon(this.onScreen(plate.corners()))));
            case Bone.Cage cage -> this.cage(this.onScreen(cage.neck()), this.onScreen(cage.hips()), cage.atNeck() * this.radius,
                    cage.atHips() * this.radius);
            case Bone.Skull skull -> {
                double[] middle = this.onScreen(skull.middle());
                this.skull(middle[0], middle[1], skull.reach() * this.radius);
            }
            case Bone.Socket socket -> {
                double[] middle = this.onScreen(socket.middle());
                this.holes.add(disc(middle[0], middle[1], socket.reach() * this.radius));
            }
        }
    }

    private double[][] onScreen(List<BeingPoint> points) {
        return points.stream().map(this::onScreen).toArray(double[][]::new);
    }

    private double[] onScreen(BeingPoint point) {
        return new double[] {point.x() * this.radius, point.screenY() * this.radius};
    }

    private void shaft(double[][] points, double from, double to) {
        for (int i = 0; i < points.length; i++) {
            double wide = wide(points.length, i, from, to);
            this.shafts.append(knob(points[i][0], points[i][1], wide / 2), false);
            if (i > 0) {
                this.shafts.append(tapered(points[i - 1], points[i], wide(points.length, i - 1, from, to), wide), false);
            }
        }
    }

    private static double wide(int points, int i, double from, double to) {
        return Math.max(THINNEST_PIXELS, from + (to - from) * i / Math.max(1, points - 1));
    }

    private static Path2D.Double tapered(double[] a, double[] b, double wideAt, double wideTo) {
        double length = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1]));
        double nx = -(b[1] - a[1]) / length / 2;
        double ny = (b[0] - a[0]) / length / 2;
        return FlatShapes.polygon(new double[] {a[0] + nx * wideAt, a[1] + ny * wideAt},
                new double[] {b[0] + nx * wideTo, b[1] + ny * wideTo}, new double[] {b[0] - nx * wideTo, b[1] - ny * wideTo},
                new double[] {a[0] - nx * wideAt, a[1] - ny * wideAt});
    }

    /** A spine from the neck to the hips, ribs across it bowed back toward its end. */
    private void cage(double[] neck, double[] hips, double wideAt, double wideTo) {
        this.shaft(new double[][] {neck, hips}, SPINE_WIDTH * this.radius, SPINE_WIDTH * this.radius);
        double length = Math.max(1e-6, Math.hypot(hips[0] - neck[0], hips[1] - neck[1]));
        double ux = (hips[0] - neck[0]) / length;
        double uy = (hips[1] - neck[1]) / length;
        int ribs = Math.clamp((int) Math.round(length / (RIB_APART * this.radius)), FEWEST_RIBS, MOST_RIBS);
        for (int i = 0; i < ribs; i++) {
            double along = (i + 0.3) / ribs;
            double wide = (wideAt + (wideTo - wideAt) * along) * (i == 0 ? 0.85 : 1);
            double x = neck[0] + ux * length * along;
            double y = neck[1] + uy * length * along;
            double back = Math.min(length / ribs, wide) * RIB_BOW;
            double thick = RIB_WIDTH * this.radius;
            this.shaft(new double[][] {{x - uy * wide + ux * back, y + ux * wide + uy * back}, {x - uy * wide * 0.6, y + ux * wide * 0.6},
                {x, y}, {x + uy * wide * 0.6, y - ux * wide * 0.6}, {x + uy * wide + ux * back, y - ux * wide + uy * back}}, thick, thick);
        }
    }

    /** A cranium over a jaw, its sockets, its nose and its teeth shifted the way it looks. */
    private void skull(double x, double y, double r) {
        double aside = Math.cos(this.facing);
        double down = Math.sin(this.facing);
        this.heads.add(disc(x, y, r));
        double jaw = x + aside * r * 0.2;
        this.heads.add(new Area(new RoundRectangle2D.Double(jaw - r * 0.6, y + r * 0.55, r * 1.2, r * 0.75, r * 0.35, r * 0.35)));
        double look = x + aside * r * 0.3;
        double level = y + r * (0.14 + 0.1 * down);
        for (int side = -1; side <= 1; side += 2) {
            this.holes.add(disc(look + side * r * 0.42, level, r * 0.27));
            this.holes.add(new Area(FlatShapes.sliver(jaw + side * r * 0.22, y + r * 0.8, jaw + side * r * 0.22, y + r * 1.4, r * 0.17)));
        }
        this.holes.add(new Area(FlatShapes.polygon(new double[] {look, level + r * 0.22},
                new double[] {look + r * 0.13, level + r * 0.5}, new double[] {look - r * 0.13, level + r * 0.5})));
    }

    private static Path2D.Double knob(double x, double y, double r) {
        double[][] round = new double[KNOB_SIDES][];
        for (int i = 0; i < KNOB_SIDES; i++) {
            double angle = -i * EnemyEffects.TAU / KNOB_SIDES;
            round[i] = new double[] {x + Math.cos(angle) * r, y + Math.sin(angle) * r};
        }
        return FlatShapes.polygon(round);
    }

    private static Area disc(double x, double y, double r) {
        return new Area(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
    }
}
