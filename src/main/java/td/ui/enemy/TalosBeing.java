package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/**
 * The bronze guardian, a giant cast in flat planes: broad shoulders over a heavy chest and a narrow waist, a Corinthian
 * helm whose dark visor holds two pale eyes under a red crest, and the one vein of ichor running from its neck down the
 * front of its body and its right leg to the nail at its heel. In its shell it is polished bronze and the vein only glints
 * through the seam; bare, it is dull and dark, the vein runs bright and the nail glints. Hits drain the vein from the neck
 * down. It sways as it strides. As it casts its shield anew it raises its fists and the vein flares; it dies at once, for
 * its fall is drawn lying on the floor.
 */
final class TalosBeing {

    private static final Color SHELL = new Color(154, 90, 28);
    private static final Color SHELL_DEEP = new Color(94, 52, 20);
    /** What bare bronze dulls toward. */
    private static final Color DULL = new Color(84, 62, 42);
    private static final Color CREST = new Color(196, 44, 38);
    private static final Color CREST_DARK = new Color(120, 26, 26);
    private static final Color VISOR = new Color(30, 18, 12);
    private static final Color EYES = new Color(255, 230, 170);
    private static final Color ICHOR = new Color(200, 25, 30);
    private static final Color ICHOR_HOT = new Color(255, 150, 110);
    private static final Color NAIL = new Color(255, 246, 228);
    /** How many flat sides its great masses and its limbs have. */
    private static final int GREAT = 8;
    private static final int LIMB = 6;
    /** How much longer its legs are than a man's of its breadth, a giant's. */
    private static final double TALL = 0.32;
    /** The way the front of its chest faces, and the outer front of its right leg, for what is painted on them. */
    private static final double[] CHEST = {1, 0, 0.25};
    private static final double[] SHIN = {0.7, 0.7, 0.2};

    private TalosBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.TALOS, TalosBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        if (pose.death() > 0) {
            // Dead, it kneels as the statue its frame builder draws, and no body of its own stands over that.
            return new BeingSketch().done();
        }
        TalosPoses worn = TalosPoses.numbered(pose.body());
        double step = pose.step();
        double cast = pose.cast();
        double sway = 0.06 * step;
        double bob = 0.05 * Math.abs(step) + TALL;
        double dull = worn.bare() ? 0.5 : 0;
        Color bronze = BeingPainter.mix(SHELL, DULL, dull);
        Color deep = BeingPainter.mix(SHELL_DEEP, DULL, dull * 0.6);
        BeingSketch b = new BeingSketch();
        double[][] leg = new double[2][];
        for (int side = -1; side <= 1; side += 2) {
            leg[(side + 1) / 2] = leg(b, side, step, deep, bronze);
        }
        b.cut(new double[] {0, sway * 0.5, 1.32 + bob}, new double[] {0, sway * 0.5, 1.82 + bob}, new double[] {0.48, 0.46},
                new double[] {0.36, 0.34}, GREAT, deep);
        b.cut(new double[] {0.02, sway, 1.76 + bob}, new double[] {0.04, sway, 2.86 + bob}, new double[] {0.44, 0.82},
                new double[] {0.38, 0.56}, GREAT, bronze);
        for (int side = -1; side <= 1; side += 2) {
            arm(b, side, step, cast, sway, bob, deep, bronze);
        }
        helm(b, sway * 1.3, 2.84 + bob, bronze, deep);
        vein(b, worn, cast, sway, bob, leg[1], deep);
        return b.bones(bones(sway, bob, leg, cast).done()).shadow(1.25).done();
    }

    /** A leg on {@code side} from the hip to a broad foot, swinging with the stride; where its knee and its ankle are. */
    private static double[] leg(BeingSketch b, int side, double step, Color deep, Color bronze) {
        double foot = 0.08 + side * 0.36 * step;
        double knee = 0.16 + side * 0.18 * step;
        double y = side * 0.34;
        b.cut(0, side * 0.3, 1.5 + TALL, 0.29, knee, y, 0.84 + TALL / 2, 0.25, LIMB, deep)
                .cut(knee, y, 0.84 + TALL / 2, 0.25, foot, y + side * 0.02, 0.24, 0.2, LIMB, bronze)
                .cut(foot - 0.16, y + side * 0.02, 0.1, 0.14, foot + 0.3, y + side * 0.02, 0.08, 0.12, 4, deep);
        return new double[] {knee, y, foot, y + side * 0.02};
    }

    /** An arm on {@code side} from its square shoulder to a fist, swinging against the stride; raised as it casts. */
    private static void arm(BeingSketch b, int side, double step, double cast, double sway, double bob, Color deep, Color bronze) {
        double swing = -side * 0.36 * step * (1 - cast);
        double sy = side * 0.9 + sway;
        double sz = 2.56 + bob;
        double ex = 0.06 + 0.5 * swing + 0.1 * cast;
        double ey = side * (0.98 + 0.3 * cast) + sway;
        double ez = 1.92 + bob + 0.9 * cast;
        double fx = 0.2 + swing + 0.12 * cast;
        double fy = side * (0.98 + 0.56 * cast) + sway;
        double fz = 1.3 + bob + 1.9 * cast;
        b.cut(0, sy, sz, 0.23, ex, ey, ez, 0.21, LIMB, deep)
                .cut(ex, ey, ez, 0.21, fx, fy, fz, 0.19, LIMB, bronze)
                .cut(fx - 0.04 * (1 - cast), fy, fz + 0.1 - 0.2 * cast, 0.21, fx + 0.04 * (1 - cast), fy, fz - 0.14 + 0.32 * cast, 0.19,
                        LIMB, deep)
                .cut(0, side * 0.58 + sway, 2.82 + bob, 0.3, 0, side * 1.1 + sway, 2.66 + bob, 0.28, LIMB, bronze);
    }

    /** Its neck and helm from {@code neck} up: a Corinthian helm, the T of its visor dark with two pale eyes, a red crest. */
    private static void helm(BeingSketch b, double y, double neck, Color bronze, Color deep) {
        double low = neck + 0.16;
        double high = neck + 0.8;
        b.cut(0.02, y, neck - 0.04, 0.22, 0.04, y, low + 0.06, 0.2, LIMB, deep)
                .cut(new double[] {0.05, y, low}, new double[] {0.02, y, high}, new double[] {0.4, 0.36}, new double[] {0.5, 0.44}, GREAT,
                        bronze);
        double front = 0.05 + 0.5 * 0.92;
        double eye = low + 0.44;
        double[] out = {1, 0, 0.1};
        b.mark(VISOR, 0.11, out, front, y - 0.28, eye, front + 0.02, y, eye, front, y + 0.28, eye)
                .mark(VISOR, 0.09, out, front + 0.01, y, eye, front - 0.02, y, low + 0.04)
                .mark(EYES, 0.05, out, front + 0.02, y - 0.22, eye + 0.01, front + 0.02, y - 0.1, eye + 0.01)
                .mark(EYES, 0.05, out, front + 0.02, y + 0.1, eye + 0.01, front + 0.02, y + 0.22, eye + 0.01);
        double[][] crest = {{0.34, y, high - 0.02}, {0.14, y, high + 0.48}, {-0.26, y, high + 0.5}, {-0.56, y, high + 0.02},
            {-0.56, y, high - 0.42}};
        for (int i = 0; i + 1 < crest.length; i++) {
            double[] p = crest[i];
            double[] q = crest[i + 1];
            Color tone = i == 0 ? CREST_DARK : CREST;
            b.cut(p, q, new double[] {0.06, 0.06}, new double[] {0.2, 0.2}, 4, tone);
        }
    }

    /**
     * The ichor's vein from the neck down the chest, the waist and the front of its right leg to the heel, as much of it
     * as is still full, draining from the top, over the dark seam it runs in; the nail at its heel once its shell is gone.
     */
    private static void vein(BeingSketch b, TalosPoses worn, double cast, double sway, double bob, double[] leg, Color deep) {
        double[][] all = {{0.26, sway, 2.98 + bob}, {0.54, sway, 2.8 + bob}, {0.48, sway + 0.06, 2.3 + bob},
            {0.38, sway + 0.12, 1.8 + bob}, {0.3, 0.26, 1.5 + TALL}, {leg[0] + 0.19, leg[1] + 0.1, 0.84 + TALL / 2}, {leg[2] + 0.14, leg[3] + 0.12, 0.26}};
        double flare = worn.bare() ? 0.4 : 0;
        // Its shell closes plates over the seam, so the ichor only glints through, a thread, until it breaks.
        double plated = worn.bare() ? 0 : 0.35;
        double width = worn.bare() ? 0.17 + 0.05 * cast : 0.05 + 0.04 * cast;
        Color ichor = BeingPainter.mix(BeingPainter.mix(ICHOR, ICHOR_HOT, 0.25 + 0.5 * Math.max(cast, flare)), deep, plated);
        Color seam = BeingPainter.mix(deep, VISOR, 0.6);
        double top = all[0][2];
        double bottom = all[all.length - 1][2];
        double reach = bottom + Math.max(0.08, worn.vein()) * (top - bottom);
        double[] bead = all[all.length - 1];
        for (int i = all.length - 1; i > 0; i--) {
            double[] low = all[i];
            double[] high = all[i - 1];
            double[] facing = i > 4 ? SHIN : CHEST;
            b.mark(seam, worn.bare() ? 0.15 : 0.1, facing, low[0], low[1], low[2], high[0], high[1], high[2]);
            if (low[2] < reach) {
                double t = Math.min(1, (reach - low[2]) / (high[2] - low[2]));
                bead = new double[] {low[0] + t * (high[0] - low[0]), low[1] + t * (high[1] - low[1]), low[2] + t * (high[2] - low[2])};
                b.mark(ichor, width, facing, low[0], low[1], low[2], bead[0], bead[1], bead[2]);
            }
        }
        b.lamp(bead[0], bead[1], bead[2], 0.07, BeingPainter.mix(EYES, ichor, plated))
                .halo(0.6, sway, 2.2 + bob, 0.85 + 0.9 * cast, ICHOR, (0.4 + 0.3 * Math.max(cast, flare)) * worn.vein() * (worn.bare() ? 1 : 0.3));
        if (worn.bare()) {
            b.lamp(leg[2] + 0.08, leg[3] + 0.2, 0.24, 0.08, NAIL).halo(leg[2] + 0.08, leg[3] + 0.2, 0.24, 0.4, NAIL, 0.5);
        }
    }

    /** A skull in its helm, a ribcage down its chest, and the bones of its arms and legs. */
    private static BoneSketch bones(double sway, double bob, double[][] leg, double cast) {
        BoneSketch bones = new BoneSketch().skull(0.06, sway * 1.3, 3.36 + bob, 0.34).cage(0.7, 0.42, 0.02, sway, 2.7 + bob, 0, sway, 1.6 + bob);
        for (int side = -1; side <= 1; side += 2) {
            double[] at = leg[(side + 1) / 2];
            bones.bone(0.14, 0, side * 0.34, 1.5 + TALL, at[0], at[1], 0.84 + TALL / 2, at[2], at[3], 0.2)
                    .bone(0.12, 0, side * 0.9 + sway, 2.56 + bob, 0.1, side * (0.98 + 0.3 * cast) + sway, 1.92 + bob + 0.9 * cast, 0.2,
                            side * (0.98 + 0.56 * cast) + sway, 1.3 + bob + 1.9 * cast);
        }
        return bones;
    }
}
