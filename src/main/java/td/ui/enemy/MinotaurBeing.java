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
 * The bull-man of the maze, hewn in flat planes and standing upright: a man's heavy trunk and humped shoulders, long arms
 * with great fists pumping as it strides, a bull's legs on dark hooves, and a bull's head over its shoulders, red eyes,
 * a pale muzzle with a gold ring in it and long pale horns swept out, forward and up. It comes in a cloak of dark oxhide
 * hung down its back, the ring's chain hanging to its knees. Its first Bloodlust tears the cloak off and lights one horn
 * from within; its second breaks the chain and lights both; each reddens its eyes and the roots of its horns. In a
 * charge it wears a stitched mantle of hide while that holds, and leans further forward and drops its head lower with
 * each step of speed, its knees driving higher and its arms wider, both horns lit at the last; as the hide breaks it
 * stumbles, pitched forward over a buckled knee, arms flung out and head thrown up. Each charge it is stopped in snaps a
 * horn off short, a jagged pale break. As it casts it drops its head and snorts a puff of steam; it dies on its knees, sinking.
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
    /** The raw bone where a horn snapped, darker than the horn's polished face, so the break shows no bright point. */
    private static final Color BROKEN = new Color(176, 154, 118);
    private static final Color BLOOD = BossLooks.of(EnemyLook.MINOTAUR).light(false);
    private static final int GREAT = 8;
    /** Its trunk has more sides than its other masses, so it reads as muscle rather than a box. */
    private static final int ROUND = 12;
    private static final int LIMB = 6;
    private static final int HORN_SIDES = 5;
    private static final double THIGH = 0.51;
    private static final double SHIN = 0.46;
    private static final double HIP = 1.04;
    /** How long after a hoof lands its weight has sunk onto it, in strides. */
    private static final double SINKS_AFTER = 0.02;
    /** How far behind its place at rest a hoof counts as trailing the whole way. */
    private static final double TRAILS = 1.05;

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
        double dip = dip(pose.gait()) * (1 + 0.15 * rush);
        double bob = -dip - 0.3 * kneel - (stumbles ? 0.26 : 0);
        double sway = 0.05 * step + (stumbles ? 0.16 : 0);
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        for (int side = -1; side <= 1; side += 2) {
            if (stumbles && side > 0) {
                buckled(b, bones, side);
            } else {
                // The hooves pass each other as the stride starts, so what stands still stands over one of them.
                BeingPose.Foot foot = pose.foot(side > 0 ? 0.75 : 0.25);
                double ahead = foot.ahead() - kick(pose, foot, rush);
                leg(b, bones, side, ahead, foot.up() * (1 + 0.2 * rush) * (1 - 0.32 * rush * trailing(ahead)), HIP - dip);
            }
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
            arm(b, bones, side, step * (1 + 0.25 * rush), cast, stumbles, sx, sway, sz, 1 - dip);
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
     * How far its body has sunk {@code gait} of a stride in: lowest just after each hoof lands, highest as it passes over
     * the hoof that bears it.
     */
    private static double dip(double gait) {
        return 0.055 * (Math.cos(4 * Math.PI * SINKS_AFTER) - Math.cos(4 * Math.PI * (gait - SINKS_AFTER)));
    }

    /**
     * How far behind its path {@code foot} trails while it is off the ground, thrown out behind the body in each step of
     * speed of a charge: nothing as it leaves the ground and as it lands, so what it bears on never slides.
     */
    private static double kick(BeingPose pose, BeingPose.Foot foot, int rush) {
        return 0.14 * rush * Math.pow(foot.up() / pose.walk().lift(), 1.4);
    }

    /**
     * How far a hoof {@code ahead} of its place at rest trails behind it, 0 to 1. One thrown out behind in a charge goes
     * low: from the front, height and distance both raise it on the screen, and it would stand over the hump like an ear.
     */
    private static double trailing(double ahead) {
        double behind = Math.clamp(-ahead / TRAILS, 0, 1);
        return behind * behind * (3 - 2 * behind);
    }

    /**
     * A bull's leg on {@code side} from its hip, {@code hipZ} high: its hoof {@code ahead} of where it stands at rest and
     * {@code up} off the ground, hanging toe down as it is lifted, its knee bent forward by what the thigh and the shin
     * leave over.
     */
    private static void leg(BeingSketch b, BoneSketch bones, int side, double ahead, double up, double hipZ) {
        // The hip goes with its leg, a pelvis turning, so the knee is still bent as the hoof lands: a leg that straightens
        // there tips its thigh back for one pose, and a face of it changes its tone and back.
        double hip = -0.06 + 0.3 * ahead;
        double hoof = 0.06 + ahead;
        double hoofZ = 0.04 + up;
        double ankle = hoof - 0.04;
        double ankleZ = hoofZ + 0.16;
        double reach = Math.hypot(ankle - hip, hipZ - ankleZ);
        double along = (THIGH * THIGH - SHIN * SHIN + reach * reach) / (2 * reach);
        double bend = Math.sqrt(Math.max(0, THIGH * THIGH - along * along));
        double knee = hip + (along * (ankle - hip) + bend * (hipZ - ankleZ)) / reach;
        double kneeZ = hipZ + (along * (ankleZ - hipZ) + bend * (ankle - hip)) / reach;
        limbs(b, bones, side, hip, hipZ, knee, kneeZ, hoof, hoofZ, 0.3 * up);
    }

    /** The leg that gave way under it as it stumbles, its knee on the ground. */
    private static void buckled(BeingSketch b, BoneSketch bones, int side) {
        limbs(b, bones, side, -0.06, HIP, 0.34, 0.16, -0.5, 0.08, 0);
    }

    /** A leg on {@code side} through its joints: a thick thigh, a shin and a dark hoof, its toe turned {@code hangs} back. */
    private static void limbs(BeingSketch b, BoneSketch bones, int side, double hip, double hipZ, double knee, double kneeZ, double hoof,
            double hoofZ, double hangs) {
        double y = side * 0.34;
        b.cut(hip, y, hipZ, 0.26, knee, y, kneeZ, 0.21, LIMB, DARK)
                .cut(knee, y, kneeZ, 0.21, hoof - 0.04, y, hoofZ + 0.16, 0.16, LIMB, DARK)
                .cut(hoof - 0.1, y, hoofZ + 0.16, 0.18, hoof + 0.08 - hangs, y, hoofZ, 0.18, LIMB, HOOF);
        bones.bone(0.13, hip, y, hipZ, knee, y, kneeZ, hoof, y, hoofZ);
    }

    /**
     * A long arm on {@code side} from its shoulder to a great fist, {@code fistZ} high as it hangs, pumping against the
     * stride, brought forward as it casts, flung out as it stumbles.
     */
    private static void arm(BeingSketch b, BoneSketch bones, int side, double step, double cast, boolean stumbles, double sx, double sway,
            double sz, double fistZ) {
        double swing = -side * 0.4 * step;
        double forward = Math.max(0, swing);
        // In a charge the fist swings further than the elbow: an upper arm that tips forward past the slope where a cut bar
        // turns its sides over changes the tone of a face for one pose.
        double ex = sx + 0.04 + 0.5 * swing - 0.4 * Math.max(0, swing - 0.4) + 0.1 * cast + (stumbles ? 0.3 : 0);
        double ey = side * (0.96 + (stumbles ? 0.2 : 0)) + sway;
        double ez = sz - 0.6 + (stumbles ? 0.2 : 0);
        double fx = sx + 0.24 + swing + 0.26 * cast + (stumbles ? 0.56 : 0);
        double fy = side * (0.88 + (stumbles ? 0.4 : 0)) + sway;
        double fz = fistZ + 0.45 * forward * forward + 0.2 * cast + (stumbles ? 0.5 : 0);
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
            // One soft see-through puff low before the muzzle, swelling and fading as it goes; low enough that from behind
            // the head hides it.
            b.halo(mx + 0.2 + 0.12 * cast, hy, mz - 0.26, 0.2 + 0.24 * cast, BREATH, 0.55 * (1 - 0.6 * cast));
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
            // A splinter of raw bone left standing on the break, its end slanting, so the stub ends jagged.
            b.cut(snap[0], snap[1], snap[2], 0.1, snap[0] + 0.06, snap[1] + side * 0.05, snap[2] + 0.12, 0.04, HORN_SIDES, BROKEN);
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
