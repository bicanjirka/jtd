package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * A hunched mass of packed snow, its small dark face low between mountainous
 * shoulders, its fists near the ground. Winter takes it over phase by phase: ice stands up along its back, then over its
 * shoulders and brow, and in its last its fur is night-dark and only its ice and eyes are bright.
 */
final class LongWinterBeing {

    private static final Color NIGHT = new Color(44, 60, 92);
    private static final Color ICE = new Color(150, 212, 250);
    private static final Color SHADOW = new Color(92, 152, 206);
    private static final Color BRIGHT_ICE = new Color(196, 238, 255);
    /** How far into the night its fur is in each phase. */
    private static final double[] NIGHTFALL = {0, 0.2, 0.45, 0.78};
    /** How tall its ice stands in each phase. */
    private static final double[] GROWN = {0.95, 1.05, 1.15, 1.3};

    /** Where a point stands on it. */
    private record Foot(double x, double y, double up) {
    }

    /** A point's own shape: its height and girth, how far it leans for its height, and the way it leans. */
    private record Spike(double height, double girth, double lean, double bearing) {
    }

    /** A point of ice, and the phase it comes with. */
    private record Point(Foot foot, Spike spike, int fromPhase) {
    }

    /** The tones of its coat from its shoulder down. */
    private record Coat(Color snow, Color flank, Color under) {
    }

    /** Its points of ice in the order hits break them off. */
    private static final List<Point> POINTS = List.of(
        new Point(new Foot(-0.4, 0.5, 1.7), new Spike(1.1, 0.17, 0.6, 2.2), 0),
        new Point(new Foot(-0.1, -0.95, 1.55), new Spike(1.5, 0.2, 0.75, -1.6), 1),
        new Point(new Foot(-0.4, -0.5, 1.7), new Spike(1.1, 0.17, 0.6, -2.2), 0),
        new Point(new Foot(0.1, 0.38, 1.9), new Spike(1.0, 0.14, 0.45, 1.5), 3),
        new Point(new Foot(-0.75, 0.35, 1.4), new Spike(1.2, 0.18, 0.9, 2.7), 2),
        new Point(new Foot(-0.1, 0.95, 1.55), new Spike(1.5, 0.2, 0.75, 1.6), 1),
        new Point(new Foot(0.1, -0.38, 1.9), new Spike(1.0, 0.14, 0.45, -1.5), 3),
        new Point(new Foot(-0.75, -0.35, 1.4), new Spike(1.2, 0.18, 0.9, -2.7), 2),
        new Point(new Foot(-0.65, 0, 1.7), new Spike(1.7, 0.22, 0.6, Math.PI), 0));
    /** How much of a point hits leave. */
    private static final double STUB = 0.35;
    private static final int CRYSTAL_SIDES = 4;

    private LongWinterBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.LONG_WINTER, LongWinterBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        BossPoses worn = BossPoses.numbered(pose.body());
        int phase = worn.phase();
        double step = pose.step();
        double cast = pose.cast();
        double night = inPhase(NIGHTFALL, phase);
        double sway = 0.05 * step;
        Color snow = BeingPainter.mix(new Color(222, 238, 250), NIGHT, night);
        Color flank = BeingPainter.mix(new Color(168, 200, 230), NIGHT, night);
        Color under = BeingPainter.mix(new Color(98, 128, 172), new Color(34, 46, 72), night);
        Color ice = phase > 2 ? BRIGHT_ICE : ICE;
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        foot(b, bones, 1, step, under);
        foot(b, bones, -1, step, under);
        b.limb(-0.05, sway * 0.5, 0.62, 0.66, -0.16, sway, 1.3, 0.84, flank)
                .stone(-0.24, sway, 1.5, 0.82, snow);
        for (int side = -1; side <= 1; side += 2) {
            arm(b, bones, side, pose, sway, new Coat(snow, flank, under));
        }
        ice(b, bones, worn, sway, ice);
        // It lifts its head out of its shoulders to breathe.
        double hx = 0.66 + 0.06 * cast;
        double hz = 1.3 + 0.36 * cast;
        Color eyes = BeingPainter.mix(new Color(120, 214, 255), Color.WHITE, Math.max(cast, phase > 2 ? 0.6 : 0.1));
        b.head(hx, sway, hz, 0.52, flank, Face.hooded(new Color(22, 32, 58), 0.74,
                Face.Eyes.glowing(phase > 2 ? 0.17 : 0.13, 0.42, 0.56, eyes)));
        if (phase > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.shard(hx - 0.02, sway + side * 0.26, hz + 0.3, 0.5, 0.12, 0.5, side * 2.2, ice, 1);
            }
        }
        if (cast > 0) {
            b.halo(hx + 0.4, sway, hz - 0.1, 0.5 + 1.1 * cast, ICE, 0.75 * cast);
        }
        if (phase > 2) {
            b.halo(hx + 0.2, sway, hz, 0.8, ICE, 0.35);
        }
        // A brute's bones, its skull low before its ribs.
        bones.cage(0.72, 0.5, -0.2, sway, 2.0, 0, sway, 0.5).skull(hx + 0.04, sway, hz + 0.06, 0.42);
        return b.bones(bones.done()).shadow(1.15).sinking(pose.death());
    }

    private static double inPhase(double[] byPhase, int phase) {
        return byPhase[Math.min(phase, byPhase.length - 1)];
    }

    private static void foot(BeingSketch b, BoneSketch bones, int side, double step, Color under) {
        double x = 0.16 + 0.2 * step * side;
        b.stone(x, side * 0.5, 0.2, 0.32, under);
        bones.bone(0.14, 0, side * 0.3, 0.5, x, side * 0.5, 0.1);
    }

    /** An arm out of the hump to a fist by the ground, swinging with the stride. */
    private static void arm(BeingSketch b, BoneSketch bones, int side, BeingPose pose, double sway, Coat coat) {
        double swing = -0.16 * pose.step() * side * (1 - pose.cast());
        double x = 0.34 + swing;
        double y = side * (1.04 + 0.1 * pose.cast()) + sway;
        double z = 0.36 + 0.5 * pose.cast();
        b.stone(-0.16, side * 0.78 + sway, 1.56, 0.46, coat.snow())
                .limb(-0.06, side * 0.92 + sway, 1.34, 0.34, x, y, z + 0.26, 0.28, coat.flank())
                .stone(x + 0.06, y, z, 0.34, coat.under());
        double elbow = 0.95 + z * 0.3;
        bones.bone(0.15, -0.1, sway, 1.9, -0.14, side * 0.74 + sway, 1.6)
                .bone(0.14, -0.14, side * 0.82 + sway, 1.5, 0.14, side * 1.06 + sway, elbow)
                .bone(0.14, 0.14, side * 1.06 + sway, elbow, x + 0.01, y, z + 0.1).hand(x + 0.04, y, z, 0.3, 0);
    }

    /** The ice standing on it, the first of it that hits have broken down to stubs. */
    private static void ice(BeingSketch b, BoneSketch bones, BossPoses worn, double sway, Color color) {
        List<Point> points = POINTS.stream().filter(point -> point.fromPhase() <= worn.phase()).toList();
        double grown = inPhase(GROWN, worn.phase());
        int broken = worn.wear() * points.size() / BossPoses.WEARS;
        for (int i = 0; i < points.size(); i++) {
            Foot at = points.get(i).foot();
            Spike spike = points.get(i).spike();
            double size = grown * (i < broken ? STUB : 1);
            double height = spike.height() * size;
            double lean = spike.lean() * height;
            double[] foot = {at.x(), at.y() + sway, at.up()};
            double[] tip = {at.x() + Math.cos(spike.bearing()) * lean, at.y() + sway + Math.sin(spike.bearing()) * lean, at.up() + height};
            point(b, foot, tip, spike.girth() * 1.25 * Math.sqrt(size), color);
            // The ice grows out of its bones.
            bones.shaft(0.16, 0.04, foot[0], foot[1], foot[2], foot[0] + (tip[0] - foot[0]) * 0.8, foot[1] + (tip[1] - foot[1]) * 0.8,
                    foot[2] + (tip[2] - foot[2]) * 0.8);
        }
    }

    /** A cut crystal from {@code foot} to {@code tip}, widest near its foot. */
    private static void point(BeingSketch b, double[] foot, double[] tip, double girth, Color color) {
        double[] middle = {foot[0] * 0.65 + tip[0] * 0.35, foot[1] * 0.65 + tip[1] * 0.35, foot[2] * 0.65 + tip[2] * 0.35};
        for (int i = 0; i < CRYSTAL_SIDES; i++) {
            double[] here = round(middle, girth, i);
            double[] next = round(middle, girth, i + 1);
            Color side = BeingPainter.mix(color, i % 2 == 0 ? Color.WHITE : SHADOW, i % 2 == 0 ? 0.45 : 0.5);
            b.facet(side, false, middle[0], middle[1], middle[2], List.of(here, next, tip));
            b.facet(side, false, middle[0], middle[1], middle[2], List.of(here, next, foot));
        }
    }

    private static double[] round(double[] middle, double girth, int i) {
        double angle = (i + 0.5) * EnemyEffects.TAU / CRYSTAL_SIDES;
        return new double[] {middle[0] + Math.cos(angle) * girth, middle[1] + Math.sin(angle) * girth, middle[2]};
    }
}
