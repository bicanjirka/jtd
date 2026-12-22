package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * The natives of the labyrinth, cast in bronze and myth: bronze and dark bronze, pale horn, and one red accent, the
 * bulls' eyes. Its member: {@link EnemyLook#BRONZE_BULL}; Talos and the Minotaur are beings of their own.
 */
final class BronzeBeings {

    private static final Color DARK_BRONZE = new Color(110, 65, 25);
    private static final Color RED = new Color(200, 25, 30);
    private static final Color RED_EYES = new Color(255, 96, 72);
    private static final Color GOLD = new Color(240, 200, 90);
    private static final Color BREATH = new Color(240, 236, 226);

    private BronzeBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.BRONZE_BULL, new WalkingDesign(BronzeBeings::bronzeBull, Gait.of(2.4, 0).fine()));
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
}
