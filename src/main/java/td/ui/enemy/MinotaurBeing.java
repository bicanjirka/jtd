package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The bull-man of the maze, hewn in flat planes and standing upright: a man's heavy trunk and humped shoulders, long arms
 * with great fists pumping as it strides, a bull's legs on dark hooves, and a bull's head over its shoulders, red eyes,
 * a pale muzzle with a gold ring in it and long pale horns swept out, forward and up. It comes in a cloak of dark oxhide
 * hung down its back, the ring's chain hanging to its knees. Its first Bloodlust tears the cloak off and lights one horn
 * from within; its second breaks the chain and lights both; each reddens its eyes and the roots of its horns. In a
 * charge it wears a stitched mantle of hide while that holds, and leans further forward and drops its head lower with
 * each step of speed, its stride lengthening, both horns lit at the last; as the hide breaks it stumbles, pitched forward
 * over a buckled knee, arms flung out and head thrown up. Each charge it is stopped in snaps a horn off short, a jagged
 * pale break. As it casts it drops its head and snorts steam; it dies on its knees, sinking.
 */
final class MinotaurBeing {

    private static final Color HORN = new Color(236, 226, 200);
    private static final Color LIT = BossLooks.of(EnemyLook.MINOTAUR).light(true);
    private static final Color RED_EYES = new Color(255, 96, 72);
    private static final Color GOLD = new Color(240, 200, 90);
    private static final Color BREATH = new Color(252, 250, 244);
    private static final Color HIDE = new Color(160, 84, 50);
    private static final Color DARK = new Color(92, 52, 38);
    /** A bull's shoulders are darker than its flanks, so the lit top of its hump stays a mid tone. */
    private static final Color HUMP = new Color(122, 64, 40);
    private static final Color HOOF = new Color(36, 26, 24);
    private static final Color MUZZLE = new Color(190, 132, 100);
    private static final Color OXHIDE = new Color(84, 54, 38);
    private static final Color OXHIDE_LIT = new Color(112, 74, 50);
    /** The raw bone where a horn snapped, duller than the horn's polished face. */
    private static final Color BROKEN = new Color(226, 206, 168);
    private static final Color BLOOD = BossLooks.of(EnemyLook.MINOTAUR).light(false);
    private static final int GREAT = 8;
    /** Its trunk has more sides than its other masses, so it reads as muscle rather than a box. */
    private static final int ROUND = 12;
    private static final int LIMB = 6;
    private static final int HORN_SIDES = 5;

    private MinotaurBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.MINOTAUR, MinotaurBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        MinotaurPoses worn = MinotaurPoses.numbered(pose.body());
        double step = pose.step();
        boolean stumbles = worn.stance() == MinotaurPoses.STUMBLING;
        int rush = stumbles ? 0 : worn.stance();
        double kneel = Math.min(1, 2 * pose.death());
        // A charge drops its head like a cast does, lower with each step of speed; dying, it sinks to its knees head down.
        double cast = Math.max(pose.cast(), Math.max(0.3 * rush, kneel));
        // Upright as a man, it leans further into each step of speed; stumbling, it pitches forward over a buckled knee.
        double lean = 0.13 * rush + (stumbles ? 0.42 : 0) + 0.3 * kneel;
        double bob = 0.06 * Math.abs(step) - 0.3 * kneel - (stumbles ? 0.26 : 0);
        double sway = 0.05 * step + (stumbles ? 0.16 : 0);
        double stride = 1 + 0.3 * rush;
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        for (int side = -1; side <= 1; side += 2) {
            leg(b, bones, side, step * stride, stumbles && side > 0);
        }
        double sx = lean;
        double sz = 2.22 + bob - 0.4 * lean;
        b.cut(new double[] {-0.06, sway * 0.5, 0.92 + bob}, new double[] {-0.04, sway * 0.5, 1.24 + bob}, new double[] {0.42, 0.44},
                new double[] {0.32, 0.34}, GREAT, DARK);
        b.cut(new double[] {-0.04, sway, 1.16 + bob}, new double[] {sx, sway, sz}, new double[] {0.4, 0.78}, new double[] {0.34, 0.46}, ROUND,
                HIDE);
        // The hump of its shoulders, so their top is slopes the light runs over rather than one flat lid.
        b.cut(new double[] {sx - 0.04, sway, sz - 0.04}, new double[] {sx - 0.1, sway, sz + 0.2}, new double[] {0.78, 0.36},
                new double[] {0.46, 0.26}, ROUND, HUMP);
        bones.cage(0.78, 0.44, sx, sway, sz - 0.1, -0.04, sway, 1.1 + bob);
        for (int side = -1; side <= 1; side += 2) {
            arm(b, bones, side, step * stride, cast, stumbles, sx, sway, sz);
        }
        if (worn.phase() == 0) {
            cloak(b, sx, sway, sz, bob);
        }
        if (worn.hide()) {
            mantle(b, sx, sway, sz);
        }
        double hx = sx + 0.14 + 0.26 * cast + (stumbles ? 0.14 : 0);
        double hy = sway * 1.4;
        double hz = sz + 0.36 - 0.32 * cast + (stumbles ? 0.2 : 0);
        double tilt = stumbles ? -0.6 : 0.1 + 0.3 * cast;
        head(b, bones, worn, hx, hy, hz, tilt, cast, rush);
        return b.bones(bones.done()).shadow(1.1).sinking(pose.death());
    }

    /**
     * A bull's leg on {@code side}: a thick thigh, a shin and a dark hoof, the leading knee raised high with the stride, or
     * {@code buckled} to the ground.
     */
    private static void leg(BeingSketch b, BoneSketch bones, int side, double step, boolean buckled) {
        double ahead = side * step;
        double hoof = buckled ? -0.5 : 0.06 + 0.46 * ahead;
        double hoofZ = buckled ? 0.08 : 0.04 + 0.22 * Math.max(0, ahead);
        double knee = buckled ? 0.34 : 0.14 + 0.36 * ahead;
        double kneeZ = buckled ? 0.16 : 0.6 + 0.2 * Math.max(0, ahead);
        double y = side * 0.34;
        b.cut(-0.06, side * 0.28, 1.04, 0.26, knee, y, kneeZ, 0.21, LIMB, DARK)
                .cut(knee, y, kneeZ, 0.21, hoof - 0.04, y, hoofZ + 0.16, 0.16, LIMB, DARK)
                .cut(hoof - 0.1, y, hoofZ + 0.16, 0.18, hoof + 0.08, y, hoofZ, 0.18, LIMB, HOOF);
        bones.bone(0.13, -0.06, side * 0.34, 1.04, knee, y, kneeZ, hoof, y, hoofZ);
    }

    /**
     * A long arm on {@code side} from its shoulder to a great fist, pumping against the stride, brought forward as it casts,
     * flung out as it stumbles.
     */
    private static void arm(BeingSketch b, BoneSketch bones, int side, double step, double cast, boolean stumbles, double sx, double sway,
            double sz) {
        double swing = -side * 0.4 * step;
        double ex = sx + 0.04 + 0.5 * swing + 0.1 * cast + (stumbles ? 0.3 : 0);
        double ey = side * (0.96 + (stumbles ? 0.2 : 0)) + sway;
        double ez = sz - 0.6 + (stumbles ? 0.2 : 0);
        double fx = sx + 0.24 + swing + 0.26 * cast + (stumbles ? 0.56 : 0);
        double fy = side * (0.88 + (stumbles ? 0.4 : 0)) + sway;
        double fz = 1.0 + 0.36 * Math.max(0, swing) + 0.2 * cast + (stumbles ? 0.5 : 0);
        b.cut(sx - 0.04, side * 0.54 + sway, sz - 0.02, 0.3, sx - 0.06, side * 0.9 + sway, sz - 0.16, 0.26, LIMB, HUMP)
                .cut(sx - 0.06, side * 0.92 + sway, sz - 0.14, 0.22, ex, ey, ez, 0.19, LIMB, HIDE)
                .cut(ex, ey, ez, 0.18, fx, fy, fz + 0.12, 0.16, LIMB, HIDE)
                .cut(fx - 0.02, fy, fz + 0.2, 0.21, fx + 0.06, fy, fz - 0.12, 0.21, LIMB, DARK);
        bones.bone(0.12, sx - 0.06, side * 0.9 + sway, sz - 0.18, ex, ey, ez, fx, fy, fz).hand(fx, fy, fz, 0.24, 0);
    }

    /**
     * Its bull's head at ({@code hx, hy, hz}) over its shoulders, its muzzle tipped {@code tilt} down: red eyes, the gold
     * ring and its chain until the second Bloodlust, and horns swept out, forward and up, lit by Bloodlust or a full charge, broken
     * by stopped charges; as it casts, two jets of breath from its nostrils.
     */
    private static void head(BeingSketch b, BoneSketch bones, MinotaurPoses worn, double hx, double hy, double hz, double tilt, double cast,
            int rush) {
        double mx = hx + 0.46;
        double mz = hz - 0.46 * tilt - 0.14;
        b.cut(new double[] {hx - 0.22, hy, hz + 0.12}, new double[] {hx + 0.22, hy, hz - 0.22 * tilt}, new double[] {0.36, 0.32},
                new double[] {0.34, 0.32}, GREAT, HIDE)
                .cut(new double[] {hx + 0.18, hy, hz - 0.22 * tilt - 0.04}, new double[] {mx, hy, mz}, new double[] {0.28, 0.23},
                        new double[] {0.24, 0.19}, GREAT, MUZZLE);
        bones.skull(hx + 0.1, hy, hz, 0.34);
        Color eyes = BeingPainter.mix(RED_EYES, BLOOD, 0.3 * worn.phase());
        for (int side = -1; side <= 1; side += 2) {
            b.lamp(hx + 0.16, hy + side * 0.28, hz + 0.08 - 0.2 * tilt, 0.07, eyes);
        }
        if (worn.phase() < 2) {
            ring(b, mx + 0.06, hy, mz - 0.12);
        }
        for (int side = -1; side <= 1; side += 2) {
            int horn = side < 0 ? 0 : 1;
            // Bloodlust lights a whole horn before a broken one, so a lit stub only shows once both are lit.
            int order = horn >= worn.broken() ? horn - worn.broken() : 2 - worn.broken() + horn;
            boolean lit = worn.phase() > order || rush == MinotaurPoses.CHARGING;
            horn(b, side, hx, hy, hz, cast, lit, horn < worn.broken(), worn.phase());
        }
        if (cast > 0) {
            for (int side = -1; side <= 1; side += 2) {
                // Thin wisps fanning out, so it reads as breath rather than anything solid.
                for (int wisp = 0; wisp < 2; wisp++) {
                    double reach = (0.3 + 0.4 * cast) * (1 - 0.3 * wisp);
                    double out = 0.2 + 0.5 * wisp;
                    b.sheerLimb(mx + 0.14, hy + side * 0.1, mz - 0.08, 0.02, mx + 0.14 + reach, hy + side * (0.1 + out * reach),
                            mz - 0.08 - 0.3 * reach, 0.045, BREATH, 0.6);
                }
            }
        }
    }

    /**
     * A long pale horn on {@code side}: out from the poll, then well forward and up to a point, lower as it lowers its
     * head, or snapped off short past its bend, the break a jagged end of raw bone, unlit.
     */
    private static void horn(BeingSketch b, int side, double hx, double hy, double hz, double cast, boolean lit, boolean broken, int phase) {
        Color color = lit ? BeingPainter.mix(HORN, LIT, 0.6) : HORN;
        double[] root = {hx - 0.1, hy + side * 0.28, hz + 0.22};
        // Reaching well forward as well as out, so the pair stays two horns seen from the side.
        double[] bend = {hx + 0.1, hy + side * 0.76, hz + 0.26};
        double[] tip = {hx + 0.86 + 0.1 * cast, hy + side * 0.88, hz + 0.78 - 0.3 * cast};
        b.cut(root[0], root[1], root[2], 0.16, bend[0], bend[1], bend[2], 0.12, HORN_SIDES,
                phase > 0 ? BeingPainter.mix(color, BLOOD, 0.3 * phase) : color);
        if (broken) {
            double[] snap = {bend[0] + 0.02, bend[1] + side * 0.04, bend[2] + 0.16};
            b.cut(bend[0], bend[1], bend[2], 0.12, snap[0], snap[1], snap[2], 0.11, HORN_SIDES, color);
            List<double[]> jag = new ArrayList<>();
            // Begun and ended on an inner corner, so its first three corners and its last three both turn as the whole does.
            for (int i = 0; i < 9; i++) {
                double a = Math.PI * 2 * i / 9;
                double r = i % 2 == 0 ? 0.07 : 0.14;
                jag.add(new double[] {snap[0] + r * Math.cos(a), snap[1] + side * r * Math.sin(a), snap[2] + (i % 2 == 0 ? 0 : 0.08)});
            }
            b.facet(BROKEN, false, snap[0], snap[1], snap[2] - 1, jag);
        } else {
            b.cut(bend[0], bend[1], bend[2], 0.12, tip[0], tip[1], tip[2], 0.03, HORN_SIDES, color);
        }
        if (lit && !broken) {
            b.halo(bend[0] + 0.2, bend[1], bend[2] + 0.16, 0.6, LIT, 0.55);
        }
    }

    /** The gold ring through its muzzle and the chain hanging from it. */
    private static void ring(BeingSketch b, double x, double y, double z) {
        double r = 0.11;
        double[] at = new double[3 * 7];
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * 2 * i / 6;
            at[3 * i] = x + r * Math.cos(a);
            at[3 * i + 1] = y;
            at[3 * i + 2] = z - r * Math.sin(a);
        }
        for (int i = 0; i < 6; i++) {
            b.limb(at[3 * i], at[3 * i + 1], at[3 * i + 2], 0.035, at[3 * i + 3], at[3 * i + 4], at[3 * i + 5], 0.035, GOLD);
        }
        b.limb(x - 0.02, y, z - r, 0.03, x - 0.2, y, z - 0.7, 0.03, GOLD).limb(x - 0.2, y, z - 0.7, 0.03, x - 0.46, y + 0.1, 0.4, 0.03, GOLD);
    }

    /** The dark oxhide hung from its shoulders down its back to its hips, ending in tatters. */
    private static void cloak(BeingSketch b, double sx, double sway, double sz, double bob) {
        double[][] top = {{sx - 0.3, -0.7 + sway, sz - 0.04}, {sx - 0.4, -0.24 + sway, sz + 0.06}, {sx - 0.4, 0.24 + sway, sz + 0.06},
            {sx - 0.3, 0.7 + sway, sz - 0.04}};
        double[][] hem = {{-0.46, -0.64 + sway, 1.0 + bob}, {-0.52, -0.22 + sway * 2, 0.92 + bob}, {-0.52, 0.22 + sway * 2, 0.92 + bob},
            {-0.46, 0.64 + sway, 1.0 + bob}};
        double[][] tatters = {{-0.52, -0.44 + sway * 2, 0.76 + bob}, {-0.56, sway * 2, 0.7 + bob}, {-0.52, 0.44 + sway * 2, 0.76 + bob}};
        for (int i = 0; i + 1 < top.length; i++) {
            b.facet(i == 1 ? OXHIDE_LIT : OXHIDE, false, sx, sway, sz - 0.6, List.of(top[i], top[i + 1], hem[i + 1], tatters[i], hem[i]));
        }
    }

    /** A dark mantle of hide over its shoulders, stitched pale down its seam. */
    private static void mantle(BeingSketch b, double sx, double sway, double sz) {
        b.cut(new double[] {sx - 0.1, -0.7 + sway, sz + 0.02}, new double[] {sx - 0.1, 0.7 + sway, sz + 0.02}, new double[] {0.3, 0.3},
                new double[] {0.24, 0.24}, LIMB, OXHIDE);
        for (int stitch = -2; stitch <= 2; stitch++) {
            b.lamp(sx - 0.06, stitch * 0.28 + sway, sz + 0.27 - 0.03 * Math.abs(stitch), 0.045, HORN);
        }
    }
}
