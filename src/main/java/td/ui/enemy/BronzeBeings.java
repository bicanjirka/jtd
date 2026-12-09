package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The natives of the labyrinth, cast in bronze and myth: bronze and dark bronze, pale horn, and one red accent, the
 * bulls' eyes and the guardian's vein. Its members: {@link EnemyLook#BRONZE_BULL}, {@link EnemyLook#TALOS},
 * {@link EnemyLook#MINOTAUR}.
 */
final class BronzeBeings {

    private static final Color DARK_BRONZE = new Color(110, 65, 25);
    private static final Color HORN = new Color(235, 225, 200);
    private static final Color RED = new Color(200, 25, 30);
    private static final Color RED_EYES = new Color(255, 96, 72);
    private static final Color GOLD = new Color(240, 200, 90);
    private static final Color BREATH = new Color(240, 236, 226);

    private BronzeBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(
                EnemyLook.BRONZE_BULL, BronzeBeings::bronzeBull,
                EnemyLook.MINOTAUR, BronzeBeings::minotaur,
                EnemyLook.TALOS, BronzeBeings::talos);
    }

    /**
     * A small bull cast in bronze: a chunky barrel on four short legs, galloping, its big head carried low under thick
     * dark horns that curve out and forward, red eyes, a pale muzzle. Rank adds a gold nose ring, then a dark crest
     * along its neck, then gilded horn tips and a red crest. As it casts it lowers its head and snorts; it dies by
     * folding onto the ground.
     */
    private static Being bronzeBull(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double gone = pose.death();
        double fold = 1 - 0.55 * gone;
        double splay = 1 + 0.6 * gone;
        double bob = 0.1 * Math.abs(step) * fold;
        double pitch = 0.06 * step * fold;
        Color bronze = new Color(190, 120, 50);
        Color brow = new Color(206, 138, 64);
        Color pale = new Color(226, 172, 108);
        BeingSketch b = new BeingSketch();
        for (int side = -1; side <= 1; side += 2) {
            double front = 0.36 + 0.36 * step;
            double hind = -0.43 - 0.36 * step;
            b.limb(0.26, side * 0.43, 0.86 * fold + bob + pitch, 0.29, front, side * 0.48 * splay, 0.19, 0.23, DARK_BRONZE)
                    .limb(-0.41, side * 0.43, 0.84 * fold + bob - pitch, 0.3, hind, side * 0.48 * splay, 0.19, 0.23, DARK_BRONZE);
        }
        b.limb(-1.01, 0, 1.3 * fold + bob, 0.08, -1.25, 0.17 * step, 0.86 * fold, 0.06, DARK_BRONZE)
                .ball(-1.27, 0.17 * step, 0.79 * fold, 0.12, DARK_BRONZE)
                .limb(-0.36, 0, 1.13 * fold + bob - pitch, 0.74, 0.05, 0, 1.2 * fold + bob + pitch, 0.84, bronze);
        if (pose.atLeast(RankLook.ELITE)) {
            Color crest = pose.atLeast(RankLook.CHAMPION) ? RED : DARK_BRONZE;
            b.limb(0.5, 0, 1.82 * fold + bob + pitch, 0.16, -0.32, 0, 1.86 * fold + bob - pitch, 0.1, crest);
        }
        double hx = 0.79 + 0.1 * cast;
        double hz = (1.03 - 0.22 * cast) * fold + bob + pitch;
        b.head(hx, 0, hz, 0.74, brow, Face.bare(Face.Eyes.glowing(0.09, 0.6, 0.32, RED_EYES)))
                .ball(hx + 0.58, 0, hz - 0.22, 0.37, pale);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(hx + 0.82, 0, hz - 0.46, 0.13, GOLD);
        }
        Color tip = pose.atLeast(RankLook.CHAMPION) ? GOLD : DARK_BRONZE;
        for (int side = -1; side <= 1; side += 2) {
            b.limb(hx - 0.07, side * 0.48, hz + 0.41, 0.3, hx + 0.05, side * 1.2, hz + 0.53, 0.19, DARK_BRONZE)
                    .limb(hx + 0.05, side * 1.2, hz + 0.53, 0.19, hx + 0.62, side * 1.3, hz + 0.86, 0.06, tip);
        }
        if (cast > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.sheer(hx + 0.98 + 0.17 * cast, side * (0.14 + 0.14 * cast), hz - 0.29, 0.1 + 0.17 * cast, BREATH, 0.6);
            }
        }
        return b.shadow(1.2 * splay).done();
    }

    /**
     * The bull-headed brute of the maze: a huge brown head under wide pale horns, red eyes, a gold ring in its nose,
     * heavy shoulders and fists, small legs. As it casts it drops its head for a charge and snorts; it dies sinking.
     */
    private static Being minotaur(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double bob = 0.05 * Math.abs(step);
        double sway = 0.04 * step;
        Color hide = new Color(160, 92, 55);
        Color body = new Color(136, 78, 46);
        Color dark = new Color(96, 54, 34);
        Color muzzle = new Color(198, 140, 100);
        BeingSketch b = new BeingSketch()
                .ball(0.14 + 0.24 * step, 0.3, 0.14, 0.18, dark)
                .ball(0.14 - 0.24 * step, -0.3, 0.14, 0.18, dark)
                .limb(0.05, 0.3, 0.6, 0.18, 0.14 + 0.24 * step, 0.3, 0.2, 0.14, dark)
                .limb(0.05, -0.3, 0.6, 0.18, 0.14 - 0.24 * step, -0.3, 0.2, 0.14, dark)
                .limb(0, 0, 0.7 + bob, 0.42, 0.04, sway, 1.12 + bob, 0.6, body);
        for (int side = -1; side <= 1; side += 2) {
            double swing = -side * 0.2 * step;
            double fx = 0.2 + swing + 0.2 * cast;
            double fy = side * 0.84 + sway;
            double fz = 0.62 + bob + 0.2 * cast;
            b.ball(0.02, side * 0.58 + sway, 1.24 + bob, 0.36, body)
                    .limb(0.02, side * 0.66 + sway, 1.2 + bob, 0.2, fx, fy, fz, 0.16, body)
                    .ball(fx, fy, fz, 0.24, dark);
        }
        double hx = 0.3 + 0.18 * cast;
        double hy = sway * 1.4;
        double hz = 1.72 + bob - 0.22 * cast;
        b.head(hx, hy, hz, 0.58, hide, Face.bare(Face.Eyes.glowing(0.09, 0.55, 0.38, RED_EYES)))
                .ball(hx + 0.44, hy, hz - 0.18, 0.3, muzzle)
                .ball(hx + 0.62, hy, hz - 0.36, 0.1, GOLD);
        // Horns kept nearly level, swept out and forward: seen from above they stay a pair in every facing.
        for (int side = -1; side <= 1; side += 2) {
            double tipX = hx + 0.42 + 0.2 * cast;
            b.limb(hx - 0.04, hy + side * 0.4, hz + 0.24, 0.17, hx + 0.02, hy + side * 0.92, hz + 0.26, 0.11, HORN)
                    .limb(hx + 0.02, hy + side * 0.92, hz + 0.26, 0.11, tipX, hy + side * 1.14, hz + 0.34 - 0.2 * cast, 0.035, HORN);
        }
        if (cast > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.sheer(hx + 0.78 + 0.14 * cast, hy + side * (0.1 + 0.1 * cast), hz - 0.36, 0.06 + 0.14 * cast, BREATH, 0.6);
            }
        }
        return b.shadow(0.95).sinking(pose.death());
    }

    /**
     * The bronze guardian: a tall giant in a crested helm, two pale eyes in its visor, and the one red vein of ichor
     * running from its neck down to its ankle. It sways as it strides. As it casts its shield anew it raises its arms
     * and the vein flares; it dies as the ichor drains out of the vein and it settles.
     */
    private static Being talos(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double gone = pose.death();
        double sway = 0.08 * step;
        double bob = 0.05 * Math.abs(step);
        Color bronze = new Color(238, 186, 84);
        Color deep = new Color(184, 128, 52);
        Color crest = new Color(214, 48, 40);
        Color visor = new Color(52, 30, 16);
        Color eyes = new Color(255, 226, 160);
        BeingSketch b = new BeingSketch();
        for (int side = -1; side <= 1; side += 2) {
            double fx = 0.1 + side * 0.34 * step;
            b.limb(0, side * 0.29, 1.51 + bob, 0.25, fx, side * 0.31, 0.29, 0.17, deep)
                    .ball(fx + 0.07, side * 0.31, 0.16, 0.21, deep);
        }
        b.limb(0, sway * 0.5, 1.46 + bob, 0.39, 0, sway * 0.5, 1.66 + bob, 0.43, deep)
                .limb(0, sway, 1.77 + bob, 0.42, 0.03, sway, 2.55 + bob, 0.57, bronze);
        double raise = 1.43 * cast;
        for (int side = -1; side <= 1; side += 2) {
            double swing = -side * 0.23 * step;
            double fx = 0.16 + swing + 0.16 * cast;
            double fy = side * (0.68 + 0.31 * cast) + sway;
            double fz = 1.66 + bob + raise;
            b.ball(0, side * 0.6 + sway, 2.63 + bob, 0.26, bronze)
                    .limb(0, side * 0.65 + sway, 2.55 + bob, 0.16, fx, fy, fz, 0.14, bronze)
                    .ball(fx, fy, fz, 0.18, deep);
        }
        double hy = sway * 1.3;
        double hz = 3.56 + bob;
        b.limb(0.03, hy, hz - 0.65, 0.21, 0.05, hy, hz - 0.26, 0.18, deep)
                .head(0.08, hy, hz, 0.44, bronze, Face.hooded(visor, 0.5, Face.Eyes.glowing(0.12, 0.42, 0.1, eyes)))
                .limb(0.3, hy, hz + 0.34, 0.12, -0.05, hy, hz + 1.05, 0.24, crest)
                .limb(-0.05, hy, hz + 1.05, 0.24, -0.6, hy, hz + 0.4, 0.1, crest);
        double vein = 1 - gone;
        Color ichor = BeingPainter.mix(BeingPainter.mix(RED, new Color(255, 150, 110), 0.25 + 0.5 * cast), deep, 0.5 * gone);
        b.mark(ichor, 0.18 + 0.05 * cast, new double[] {1, 0, 0.25}, veinPath(sway, bob, vein))
                .halo(0.57, sway, 2.16 + bob, 0.85 + 0.9 * cast, RED, (0.4 + 0.3 * cast) * vein);
        return b.shadow(1.1).sinking(0.7 * gone);
    }

    /**
     * The ichor's way down the front of the body from the neck to the ankle, as much of it as {@code left} (0 to 1) of
     * the ichor still fills, draining from the top.
     */
    private static double[] veinPath(double sway, double bob, double left) {
        double[][] all = {{0.42, sway, 2.86 + bob}, {0.58, sway, 2.42 + bob}, {0.48, sway + 0.05, 1.87 + bob},
            {0.26, 0.23, 1.46 + bob}, {0.29, 0.29, 0.86}, {0.26, 0.31, 0.31}};
        double top = all[0][2];
        double bottom = all[all.length - 1][2];
        double reach = bottom + Math.max(0.08, left) * (top - bottom);
        List<Double> path = new ArrayList<>();
        for (int i = all.length - 1; i >= 0; i--) {
            double[] p = all[i];
            if (p[2] <= reach) {
                path.addAll(List.of(p[0], p[1], p[2]));
            } else {
                double[] below = all[i + 1];
                double t = (reach - below[2]) / (p[2] - below[2]);
                path.addAll(List.of(below[0] + t * (p[0] - below[0]), below[1] + t * (p[1] - below[1]), reach));
                break;
            }
        }
        return path.stream().mapToDouble(Double::doubleValue).toArray();
    }
}
