package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/**
 * The bull-headed brute of the maze: a huge brown head under wide pale horns, red eyes, heavy shoulders and fists, small
 * legs. It comes in a cloak of oxhide with a gold ring and chain in its nose. Its first Bloodlust tears the cloak off and
 * lights one horn from within; its second breaks the chain and lights both; each reddens its eyes and the roots of its
 * horns. In a charge it wears a stitched mantle of hide while that holds, and drops its head lower with each step of speed,
 * both horns lit at the last; as the hide breaks it stumbles, head thrown up. Each charge it is stopped in breaks a horn's
 * tip off. As it casts it drops its head and snorts; it dies on its knees, sinking.
 */
final class MinotaurBeing {

    private static final Color HORN = new Color(235, 225, 200);
    private static final Color LIT = BossLooks.of(EnemyLook.MINOTAUR).light(true);
    private static final Color RED_EYES = new Color(255, 96, 72);
    private static final Color GOLD = new Color(240, 200, 90);
    private static final Color BREATH = new Color(240, 236, 226);
    private static final Color HIDE = new Color(160, 92, 55);
    private static final Color BODY = new Color(136, 78, 46);
    private static final Color DARK = new Color(96, 54, 34);
    private static final Color MUZZLE = new Color(198, 140, 100);
    private static final Color OXHIDE = new Color(74, 50, 36);
    private static final Color BLOOD = BossLooks.of(EnemyLook.MINOTAUR).light(false);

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
        double bob = 0.05 * Math.abs(step) - 0.34 * kneel;
        double sway = 0.04 * step;
        BeingSketch b = new BeingSketch()
                .ball(0.14 + 0.24 * step, 0.3, 0.14, 0.18, DARK)
                .ball(0.14 - 0.24 * step, -0.3, 0.14, 0.18, DARK)
                .limb(0.05, 0.3, 0.6, 0.18, 0.14 + 0.24 * step, 0.3, 0.2, 0.14, DARK)
                .limb(0.05, -0.3, 0.6, 0.18, 0.14 - 0.24 * step, -0.3, 0.2, 0.14, DARK)
                .limb(0, 0, 0.7 + bob, 0.42, 0.04, sway, 1.12 + bob, 0.6, BODY);
        for (int side = -1; side <= 1; side += 2) {
            double swing = -side * 0.2 * step;
            double fx = 0.2 + swing + 0.2 * cast;
            double fy = side * 0.84 + sway;
            double fz = 0.62 + bob + 0.2 * cast;
            b.ball(0.02, side * 0.58 + sway, 1.24 + bob, 0.36, BODY)
                    .limb(0.02, side * 0.66 + sway, 1.2 + bob, 0.2, fx, fy, fz, 0.16, BODY)
                    .ball(fx, fy, fz, 0.24, DARK);
        }
        if (worn.phase() == 0) {
            b.limb(-0.22, sway, 1.36 + bob, 0.66, -0.3, sway, 0.82 + bob, 0.52, OXHIDE);
        }
        if (worn.hide()) {
            mantle(b, sway, bob);
        }
        double hx = 0.3 + 0.18 * cast;
        double hy = sway * 1.4 + (stumbles ? 0.26 : 0);
        double hz = 1.72 + bob - 0.22 * cast + (stumbles ? 0.16 : 0);
        Color eyes = BeingPainter.mix(RED_EYES, BLOOD, 0.3 * worn.phase());
        b.head(hx, hy, hz, 0.58, HIDE, Face.bare(Face.Eyes.glowing(0.09, 0.55, 0.38, eyes)))
                .ball(hx + 0.44, hy, hz - 0.18, 0.3, MUZZLE);
        if (worn.phase() < 2) {
            b.ball(hx + 0.62, hy, hz - 0.36, 0.1, GOLD).limb(hx + 0.62, hy, hz - 0.4, 0.03, hx + 0.5, hy, hz - 0.95, 0.03, GOLD);
        }
        // Horns kept nearly level, swept out and forward: seen from above they stay a pair in every facing.
        for (int side = -1; side <= 1; side += 2) {
            int horn = side < 0 ? 0 : 1;
            boolean lit = worn.phase() > horn || rush == MinotaurPoses.CHARGING;
            Color color = lit ? BeingPainter.mix(HORN, LIT, 0.6) : HORN;
            double tipX = hx + 0.42 + 0.2 * cast;
            b.limb(hx - 0.04, hy + side * 0.4, hz + 0.24, 0.17, hx + 0.02, hy + side * 0.92, hz + 0.26, 0.11, color);
            if (worn.phase() > 0) {
                b.ball(hx - 0.04, hy + side * 0.44, hz + 0.24, 0.17, BeingPainter.mix(HORN, BLOOD, 0.35 * worn.phase()));
            }
            if (horn >= worn.broken()) {
                b.limb(hx + 0.02, hy + side * 0.92, hz + 0.26, 0.11, tipX, hy + side * 1.14, hz + 0.34 - 0.2 * cast, 0.035, color);
            } else {
                b.ball(hx + 0.1, hy + side * 0.98, hz + 0.28, 0.09, color);
            }
            if (lit) {
                b.halo(hx + 0.1, hy + side * 0.9, hz + 0.28, 0.55, LIT, 0.55);
            }
        }
        if (cast > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.sheer(hx + 0.78 + 0.14 * cast, hy + side * (0.1 + 0.1 * cast), hz - 0.36, 0.06 + 0.14 * cast, BREATH, 0.6);
            }
        }
        return b.shadow(0.95).sinking(pose.death());
    }

    /** A dark mantle of hide over its shoulders, stitched pale down its seam. */
    private static void mantle(BeingSketch b, double sway, double bob) {
        b.limb(-0.1, -0.6 + sway, 1.3 + bob, 0.24, -0.1, 0.6 + sway, 1.3 + bob, 0.24, OXHIDE)
                .ball(-0.16, sway, 1.34 + bob, 0.3, OXHIDE);
        for (int stitch = -2; stitch <= 2; stitch++) {
            b.ball(-0.06, stitch * 0.24 + sway, 1.52 + bob - 0.04 * Math.abs(stitch), 0.04, HORN);
        }
    }
}
