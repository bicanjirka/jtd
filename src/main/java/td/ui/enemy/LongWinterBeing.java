package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/**
 * The Yeti's boss, the Long Winter: a hunched mass of packed snow, its small dark face low between mountainous
 * shoulders, its fists near the ground. Winter takes it over phase by phase: ice stands up along its back, then over its
 * shoulders and brow, and in its last its fur is night-dark and only its ice and eyes are bright.
 */
final class LongWinterBeing {

    private static final Color NIGHT = new Color(44, 60, 92);
    private static final Color ICE = new Color(150, 212, 250);
    private static final Color BRIGHT_ICE = new Color(196, 238, 255);
    /** How far into the night its fur is in each phase. */
    private static final double[] NIGHTFALL = {0, 0.2, 0.45, 0.78};
    /** How tall the ice along its back and over its shoulders stands in each phase. */
    private static final double[] SPINE_GROWN = {0.36, 0.66, 0.84, 1.1};
    private static final double[] SHOULDERS_GROWN = {0, 0, 0.7, 1};

    /** Where each point of ice stands on it ({@code x, y, z}), its height and girth, its lean and the way it leans. */
    private static final double[][] SPINE = {
        {-0.7, 0, 1.75, 1.7, 0.36, 0.75, Math.PI},
        {-0.4, 0.5, 1.8, 1.5, 0.3, 0.5, 2.2},
        {-0.4, -0.5, 1.8, 1.5, 0.3, 0.5, -2.2}};
    private static final double[][] SHOULDERS = {
        {-0.1, 0.95, 1.6, 1.5, 0.3, 0.75, 1.6},
        {-0.1, -0.95, 1.6, 1.5, 0.3, 0.75, -1.6}};

    private LongWinterBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.LONG_WINTER, LongWinterBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double night = inPhase(NIGHTFALL, pose);
        double sway = 0.05 * step;
        Color snow = BeingPainter.mix(new Color(222, 238, 250), NIGHT, night);
        Color flank = BeingPainter.mix(new Color(168, 200, 230), NIGHT, night);
        Color under = BeingPainter.mix(new Color(98, 128, 172), new Color(34, 46, 72), night);
        Color ice = pose.phase() > 2 ? BRIGHT_ICE : ICE;
        BeingSketch b = new BeingSketch()
                .stone(0.16 + 0.2 * step, 0.5, 0.2, 0.32, under)
                .stone(0.16 - 0.2 * step, -0.5, 0.2, 0.32, under)
                .limb(-0.05, sway * 0.5, 0.62, 0.66, -0.16, sway, 1.3, 0.84, flank)
                .stone(-0.24, sway, 1.5, 0.82, snow);
        for (int side = -1; side <= 1; side += 2) {
            arm(b, side, pose, sway, new Color[] {snow, flank, under});
        }
        ice(b, SPINE, inPhase(SPINE_GROWN, pose), sway, ice);
        ice(b, SHOULDERS, inPhase(SHOULDERS_GROWN, pose), sway, ice);
        // It lifts its head out of its shoulders to breathe.
        double hx = 0.66 + 0.06 * cast;
        double hz = 1.3 + 0.36 * cast;
        Color eyes = BeingPainter.mix(new Color(120, 214, 255), Color.WHITE, Math.max(cast, pose.phase() > 2 ? 0.6 : 0.1));
        b.head(hx, sway, hz, 0.52, flank, Face.hooded(new Color(22, 32, 58), 0.74,
                Face.Eyes.glowing(pose.phase() > 2 ? 0.17 : 0.13, 0.42, 0.56, eyes)));
        if (pose.phase() > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.shard(hx - 0.02, sway + side * 0.26, hz + 0.3, 0.5, 0.12, 0.5, side * 2.2, ice, 1);
            }
        }
        if (cast > 0) {
            b.halo(hx + 0.4, sway, hz - 0.1, 0.5 + 1.1 * cast, ICE, 0.75 * cast);
        }
        if (pose.phase() > 2) {
            b.halo(hx + 0.2, sway, hz, 0.8, ICE, 0.35);
        }
        return b.shadow(1.15).sinking(pose.death());
    }

    private static double inPhase(double[] byPhase, BeingPose pose) {
        return byPhase[Math.min(pose.phase(), byPhase.length - 1)];
    }

    /** An arm out of the hump to a fist by the ground, swinging with the stride; {@code coats} from its shoulder down. */
    private static void arm(BeingSketch b, int side, BeingPose pose, double sway, Color[] coats) {
        double swing = -0.16 * pose.step() * side * (1 - pose.cast());
        double lift = 0.5 * pose.cast();
        double x = 0.34 + swing;
        b.stone(-0.16, side * 0.78 + sway, 1.56, 0.46, coats[0])
                .limb(-0.06, side * 0.92 + sway, 1.34, 0.34, x, side * (1.04 + 0.1 * pose.cast()) + sway, 0.62 + lift, 0.28, coats[1])
                .stone(x + 0.06, side * (1.04 + 0.1 * pose.cast()) + sway, 0.36 + lift, 0.34, coats[2]);
    }

    /** {@code points} of ice standing on it, each {@code grown} of its height; none while they have not grown. */
    private static void ice(BeingSketch b, double[][] points, double grown, double sway, Color color) {
        if (grown <= 0) {
            return;
        }
        for (double[] p : points) {
            double height = p[3] * grown;
            double girth = p[4] * (0.4 + 0.6 * grown);
            double tipX = p[0] + Math.cos(p[6]) * p[5] * height;
            double tipY = p[1] + sway + Math.sin(p[6]) * p[5] * height;
            b.limb(p[0], p[1] + sway, p[2], girth, tipX, tipY, p[2] + height, 0.02, color)
                    .flow(p[0], p[1] + sway, p[2] + 0.1, girth * 0.4, tipX, tipY, p[2] + height, 0.02, BeingPainter.mix(color, Color.WHITE, 0.6));
        }
    }
}
