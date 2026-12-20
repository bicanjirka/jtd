package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * The bull-man of the maze, hewn in flat planes and leaning into its stride: a man's heavy shoulders and long arms with
 * great fists, a bull's legs on dark hooves, and a bull's head carried low before the shoulders, red eyes, a pale muzzle
 * with a gold ring in it and long pale horns swept out and forward. It comes in a cloak of dark oxhide over its back,
 * the ring's chain hanging to its knees. Its first Bloodlust tears the cloak off and lights one horn from within; its
 * second breaks the chain and lights both; each reddens its eyes and the roots of its horns. In a charge it wears a
 * stitched mantle of hide while that holds, and leans and drops its head lower with each step of speed, both horns lit at
 * the last; as the hide breaks it stumbles, head thrown up. Each charge it is stopped in breaks a horn's tip off. As it
 * casts it drops its head and snorts; it dies on its knees, sinking.
 */
final class MinotaurBeing {

    private static final Color HORN = new Color(236, 226, 200);
    private static final Color LIT = BossLooks.of(EnemyLook.MINOTAUR).light(true);
    private static final Color RED_EYES = new Color(255, 96, 72);
    private static final Color GOLD = new Color(240, 200, 90);
    private static final Color BREATH = new Color(240, 236, 226);
    private static final Color HIDE = new Color(160, 84, 50);
    private static final Color DARK = new Color(92, 52, 38);
    /** A bull's shoulders are darker than its flanks, so the lit top of its hump stays a mid tone. */
    private static final Color HUMP = new Color(122, 64, 40);
    private static final Color HOOF = new Color(36, 26, 24);
    private static final Color MUZZLE = new Color(190, 132, 100);
    private static final Color OXHIDE = new Color(66, 46, 34);
    private static final Color OXHIDE_LIT = new Color(104, 76, 56);
    private static final Color OXHIDE_DARK = new Color(50, 36, 28);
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
        double cast = Math.max(pose.cast(), Math.max(0.35 * rush, kneel));
        double lean = 0.18 + 0.1 * rush - (stumbles ? 0.2 : 0);
        double bob = 0.05 * Math.abs(step) - 0.3 * kneel;
        double sway = 0.04 * step;
        double stride = 1 + 0.25 * rush;
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        for (int side = -1; side <= 1; side += 2) {
            leg(b, bones, side, step * stride);
        }
        double sx = 0.02 + lean;
        double sz = 1.9 + bob - 0.3 * lean;
        b.cut(new double[] {-0.2, sway * 0.5, 0.86 + bob}, new double[] {-0.14, sway * 0.5, 1.2 + bob}, new double[] {0.44, 0.44},
                new double[] {0.34, 0.36}, GREAT, DARK);
        b.cut(new double[] {-0.16, sway, 1.12 + bob}, new double[] {sx, sway, sz}, new double[] {0.46, 0.8}, new double[] {0.38, 0.52}, ROUND,
                HIDE);
        // The hump of its shoulders, so their top is slopes the light runs over rather than one flat lid.
        b.cut(new double[] {sx, sway, sz - 0.02}, new double[] {sx - 0.12, sway, sz + 0.22}, new double[] {0.8, 0.4}, new double[] {0.52, 0.28},
                ROUND, HUMP);
        bones.cage(0.8, 0.46, sx, sway, sz - 0.1, -0.16, sway, 1.0 + bob);
        for (int side = -1; side <= 1; side += 2) {
            arm(b, bones, side, step, cast, sx, sway, sz);
        }
        if (worn.phase() == 0) {
            cloak(b, sx, sway, sz);
        }
        if (worn.hide()) {
            mantle(b, sx, sway, sz);
        }
        double hx = sx + 0.42 + 0.14 * cast;
        double hy = sway * 1.4 + (stumbles ? 0.26 : 0);
        double hz = sz - 0.08 - 0.3 * cast + (stumbles ? 0.34 : 0);
        double tilt = stumbles ? -0.3 : 0.12 + 0.22 * cast;
        head(b, bones, worn, hx, hy, hz, tilt, cast, rush);
        return b.bones(bones.done()).shadow(1.1).sinking(pose.death());
    }

    /** A bull's leg on {@code side}: a thick thigh, a shin and a dark hoof, stepping with the stride. */
    private static void leg(BeingSketch b, BoneSketch bones, int side, double step) {
        double hoof = 0.12 + side * 0.32 * step;
        double knee = 0.1 + side * 0.18 * step;
        double y = side * 0.36;
        b.cut(-0.16, side * 0.3, 1.0, 0.27, knee, y, 0.56, 0.22, LIMB, DARK)
                .cut(knee, y, 0.56, 0.22, hoof - 0.04, y, 0.18, 0.16, LIMB, DARK)
                .cut(hoof - 0.1, y, 0.2, 0.18, hoof + 0.08, y, 0.04, 0.18, LIMB, HOOF);
        bones.bone(0.13, -0.16, side * 0.36, 1.0, knee, y, 0.56, hoof, y, 0.1);
    }

    /** A long arm on {@code side} from its shoulder to a great fist, swinging against the stride, brought forward as it casts. */
    private static void arm(BeingSketch b, BoneSketch bones, int side, double step, double cast, double sx, double sway, double sz) {
        double swing = -side * 0.22 * step;
        double ex = sx + 0.06 + 0.5 * swing + 0.1 * cast;
        double ey = side * 0.96 + sway;
        double ez = sz - 0.62;
        double fx = sx + 0.3 + swing + 0.24 * cast;
        double fy = side * 0.9 + sway;
        double fz = 0.62 + 0.18 * cast;
        b.cut(sx - 0.04, side * 0.56 + sway, sz - 0.02, 0.32, sx - 0.06, side * 0.92 + sway, sz - 0.18, 0.27, LIMB, HIDE)
                .cut(sx - 0.06, side * 0.94 + sway, sz - 0.16, 0.23, ex, ey, ez, 0.2, LIMB, HIDE)
                .cut(ex, ey, ez, 0.19, fx, fy, fz + 0.12, 0.17, LIMB, HIDE)
                .cut(fx - 0.02, fy, fz + 0.2, 0.22, fx + 0.06, fy, fz - 0.12, 0.22, LIMB, DARK);
        bones.bone(0.12, sx - 0.06, side * 0.92 + sway, sz - 0.2, ex, ey, ez, fx, fy, fz).hand(fx, fy, fz, 0.24, 0);
    }

    /**
     * Its bull's head at ({@code hx, hy, hz}), its muzzle tipped {@code tilt} down: red eyes, the gold ring and its chain
     * until the second Bloodlust, and horns swept out and forward, lit by Bloodlust or a full charge, broken by stopped charges.
     */
    private static void head(BeingSketch b, BoneSketch bones, MinotaurPoses worn, double hx, double hy, double hz, double tilt, double cast,
            int rush) {
        double mx = hx + 0.5;
        double mz = hz - 0.5 * tilt - 0.12;
        b.cut(new double[] {hx - 0.24, hy, hz + 0.14}, new double[] {hx + 0.24, hy, hz - 0.24 * tilt}, new double[] {0.38, 0.34},
                new double[] {0.36, 0.34}, GREAT, HIDE)
                .cut(new double[] {hx + 0.2, hy, hz - 0.24 * tilt - 0.04}, new double[] {mx, hy, mz}, new double[] {0.3, 0.24},
                        new double[] {0.26, 0.2}, GREAT, MUZZLE);
        bones.skull(hx + 0.1, hy, hz, 0.36);
        Color eyes = BeingPainter.mix(RED_EYES, BLOOD, 0.3 * worn.phase());
        for (int side = -1; side <= 1; side += 2) {
            b.lamp(hx + 0.16, hy + side * 0.3, hz + 0.08 - 0.2 * tilt, 0.07, eyes);
        }
        if (worn.phase() < 2) {
            ring(b, mx + 0.06, hy, mz - 0.12);
        }
        for (int side = -1; side <= 1; side += 2) {
            int horn = side < 0 ? 0 : 1;
            boolean lit = worn.phase() > horn || rush == MinotaurPoses.CHARGING;
            horn(b, side, hx, hy, hz, cast, lit, horn < worn.broken(), worn.phase());
        }
        if (cast > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.sheer(mx + 0.22 + 0.14 * cast, hy + side * (0.1 + 0.1 * cast), mz - 0.1, 0.06 + 0.14 * cast, BREATH, 0.6);
            }
        }
    }

    /** A long pale horn on {@code side}: out from the poll, then forward and up to a point, or to a jagged stub once broken. */
    private static void horn(BeingSketch b, int side, double hx, double hy, double hz, double cast, boolean lit, boolean broken, int phase) {
        Color color = lit ? BeingPainter.mix(HORN, LIT, 0.6) : HORN;
        double[] root = {hx - 0.12, hy + side * 0.3, hz + 0.24};
        double[] bend = {hx - 0.02, hy + side * 0.86, hz + 0.34};
        double[] tip = {hx + 0.46 + 0.16 * cast, hy + side * 1.14, hz + 0.64 - 0.2 * cast};
        b.cut(root[0], root[1], root[2], 0.17, bend[0], bend[1], bend[2], 0.12, HORN_SIDES,
                phase > 0 ? BeingPainter.mix(color, BLOOD, 0.3 * phase) : color);
        if (broken) {
            b.cut(bend[0], bend[1], bend[2], 0.12, bend[0] + 0.12, bend[1] + side * 0.06, bend[2] + 0.08, 0.1, HORN_SIDES, color)
                    .facet(BeingPainter.mix(color, HOOF, 0.3), false, bend[0], bend[1], bend[2], List.of(
                            new double[] {bend[0] + 0.12, bend[1] + side * 0.16, bend[2] + 0.1}, new double[] {bend[0] + 0.2, bend[1], bend[2] + 0.12},
                            new double[] {bend[0] + 0.1, bend[1] + side * 0.04, bend[2] + 0.2}));
        } else {
            b.cut(bend[0], bend[1], bend[2], 0.12, tip[0], tip[1], tip[2], 0.03, HORN_SIDES, color);
        }
        if (lit) {
            b.halo(bend[0] + 0.1, bend[1], bend[2] + 0.1, 0.6, LIT, 0.55);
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

    /** The dark oxhide over its back, laid over its hump and hung down to its hips in tatters. */
    private static void cloak(BeingSketch b, double sx, double sway, double sz) {
        double[][] top = {{sx - 0.42, -0.36 + sway, sz + 0.1}, {sx - 0.5, -0.12 + sway, sz + 0.14}, {sx - 0.5, 0.12 + sway, sz + 0.14},
            {sx - 0.42, 0.36 + sway, sz + 0.1}};
        double[][] back = {{sx - 0.56, -0.62 + sway, sz - 0.12}, {sx - 0.64, -0.22 + sway, sz - 0.06}, {sx - 0.64, 0.22 + sway, sz - 0.06},
            {sx - 0.56, 0.62 + sway, sz - 0.12}};
        double[][] hem = {{-0.6, -0.56 + sway, 0.9}, {-0.7, -0.2 + sway * 2, 0.98}, {-0.7, 0.2 + sway * 2, 0.98}, {-0.6, 0.56 + sway, 0.9}};
        double[][] tatters = {{-0.68, -0.4 + sway * 2, 0.74}, {-0.76, sway * 2, 0.78}, {-0.68, 0.4 + sway * 2, 0.74}};
        for (int i = 0; i + 1 < top.length; i++) {
            b.facet(i == 1 ? OXHIDE_LIT : OXHIDE, false, sx, sway, sz - 0.4, List.of(top[i], top[i + 1], back[i + 1], back[i]))
                    .facet(i == 1 ? OXHIDE : OXHIDE_DARK, false, sx, sway, sz - 0.4, List.of(back[i], back[i + 1], hem[i + 1], tatters[i], hem[i]));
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
