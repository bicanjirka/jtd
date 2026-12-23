package td.ui.enemy;

import td.ui.being.Being;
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
 * bulls' eyes. Its member: {@link EnemyLook#BRONZE_BULL}; Talos and the Minotaur are beings of their own.
 */
final class BronzeBeings {

    private static final Color DARK_BRONZE = new Color(110, 65, 25);
    private static final Color RED_EYES = new Color(255, 96, 72);
    private static final Color GOLD = new Color(240, 200, 90);
    /** Its castings: their tops, and where their edges catch the light. */
    private static final Color POLISHED = new Color(236, 168, 78);
    private static final Color BEVEL = new Color(252, 218, 142);
    private static final Color BREATH = new Color(240, 236, 226);

    private BronzeBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.BRONZE_BULL, new WalkingDesign(BronzeBeings::bronzeBull, Gait.of(1.8, 0.2).fine()));
    }

    /**
     * A small bull cast in bronze: a round body of two castings, a broad polished plane on each, on four short legs, galloping, its big
     * head under pale horns that sweep out and curl up, red eyes, a pale muzzle. Its rank grows its horns: a bright yoke over its
     * shoulders, then a broader one and narrowed eyes, then great horns, their tips gold on a Champion. As it
     * casts it lowers its head and snorts; it dies by folding onto the ground.
     */
    private static Being bronzeBull(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double gone = pose.death();
        double fold = 1 - 0.55 * gone;
        double splay = 1 + 0.6 * gone;
        double bob = 0.07 * Math.abs(step) * fold;
        Color bronze = new Color(184, 108, 42);
        Color brow = new Color(210, 140, 62);
        Color bright = new Color(238, 190, 112);
        double z = 1.12 * fold + bob;
        double hx = 0.8 + 0.1 * cast;
        double hz = (1.42 - 0.3 * cast) * fold + bob;
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 1, on -> {
            for (int side = -1; side <= 1; side += 2) {
                for (int end = 0; end < 2; end++) {
                    BeingPose.Foot foot = pose.foot((end == 0 ? 0 : 0.5) + (side > 0 ? 0 : 1.0 / 6));
                    double hip = end == 0 ? 0.36 : -0.56;
                    on.limb(hip, side * 0.5, 0.8 * fold + bob, 0.3, hip + foot.ahead() * (1 - gone), side * 0.58 * splay, 0.24 + foot.up(), 0.24,
                            DARK_BRONZE);
                }
            }
            on.flow(-1.0, 0, z + 0.2, 0.08, -1.34, 0.12 * step, 0.9 * fold, 0.06, DARK_BRONZE)
                    .ball(-1.36, 0.12 * step, 0.82 * fold, 0.13, DARK_BRONZE);
            on.limb(-0.44, 0, z, 0.82, 0.12, 0, z + 0.06, 0.92, bronze);
            on.band(DARK_BRONZE, new double[] {-0.4, 0, z}, 0.83, new double[] {-0.33, 0, z + 0.01}, 0.84);
            casting(on, new double[] {-0.67, z, 0.78}, 0.23);
            casting(on, new double[] {0.06, z + 0.05, 0.92}, 0.33);
            AffixLooks.onBack(on, pose, new double[] {-0.38, 0, z + 0.88}, 0.05, 0.3, 0.42);
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.66, 0.8, 0.8, 0.8);
                on.cut(new double[] {0.36, -out, z + 0.34}, new double[] {0.36, 0, z + 0.72}, new double[] {0.24, 0.3}, new double[] {0.16, 0.22}, 6, bright)
                        .cut(new double[] {0.36, 0, z + 0.72}, new double[] {0.36, out, z + 0.34}, new double[] {0.3, 0.24}, new double[] {0.22, 0.16}, 6, bright);
            }
            muzzle(on, hx, hz, bright);
            on.head(hx, 0, hz, 0.7, brow, Face.bare(Face.Eyes.glowing(0.15, 0.52, 0.46, RED_EYES).narrowed(pose.atLeast(RankLook.VETERAN))));
            plane(on, new double[] {hx + 0.02, hz, 0.7}, 0.26, 30, POLISHED);
            horns(on, pose, hx, hz);
            AffixLooks.onHead(on, pose, hx, 0, hz + 0.07, 0.62);
        });
        if (cast > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.sheer(hx + 0.98 + 0.17 * cast, side * (0.14 + 0.14 * cast), hz - 0.29, 0.1 + 0.17 * cast, BREATH, 0.6);
            }
        }
        return b.shadow(1.1 * splay).done();
    }

    /**
     * What makes one casting of the Bull's back read as metal: a broad polished plane over the top of its {@code ring} ({@code x, z, r}),
     * {@code half} as long, with a hard bright edge, and a rivet at each side. It turns with the Bull, which no hide's light does.
     */
    private static void casting(BeingSketch b, double[] ring, double half) {
        plane(b, ring, half, 44, BEVEL);
        plane(b, ring, half - 0.05, 38, POLISHED);
        for (int side = -1; side <= 1; side += 2) {
            double a = Math.toRadians(side * 62);
            b.lamp(ring[0], ring[2] * Math.sin(a), ring[1] + ring[2] * Math.cos(a), 0.07, BEVEL);
        }
    }

    /** A plane with round corners over a ring of the Bull, {@code half} as long and {@code wide} degrees to either side. */
    private static void plane(BeingSketch b, double[] ring, double half, double wide, Color color) {
        int sides = 24;
        List<double[]> corners = new ArrayList<>(sides);
        for (int i = 0; i < sides; i++) {
            // The first three corners say which way it faces, so they lie at its side, where it bends least.
            double a = 2 * Math.PI * (i - 1) / sides + Math.PI / 2;
            double along = Math.signum(Math.cos(a)) * Math.sqrt(Math.abs(Math.cos(a)));
            double round = Math.toRadians(wide * Math.signum(Math.sin(a)) * Math.sqrt(Math.abs(Math.sin(a))));
            corners.add(new double[] {ring[0] + half * along, ring[2] * Math.sin(round), ring[1] + ring[2] * Math.cos(round)});
        }
        b.facet(color, true, ring[0], 0, ring[1], corners);
    }

    /** The Bull's muzzle, laid under its head, so that from behind only what stands out past the head is seen, two nostrils at its end. */
    private static void muzzle(BeingSketch b, double hx, double hz, Color bright) {
        b.limb(hx + 0.2, 0, hz - 0.2, 0.46, hx + 0.5, 0, hz - 0.3, 0.42, bright)
                .limb(hx + 0.7, -0.17, hz - 0.3, 0.38, hx + 0.7, 0.17, hz - 0.3, 0.38, bright);
        for (int side = -1; side <= 1; side += 2) {
            List<double[]> corners = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4;
                double up = 0.09 * Math.sin(a);
                corners.add(new double[] {hx + 0.94 - 0.7 * up, side * 0.24 + 0.075 * Math.cos(a), hz - 0.02 + 0.7 * up});
            }
            b.facet(DARK_BRONZE, true, hx, 0, hz - 0.6, corners);
        }
    }

    /** The Bull's horns, out of its head, round and up. */
    private static void horns(BeingSketch b, BeingPose pose, double hx, double hz) {
        double far = pose.ranked(0, 0, 0.1, 0.55, 1);
        Color horn = new Color(238, 222, 184);
        for (int side = -1; side <= 1; side += 2) {
            b.bend(new double[] {hx - 0.14, side * 0.44, hz + 0.38, 0.23}, new double[] {hx + 0.1, side * (0.9 + 0.24 * far), hz + 0.46 + 0.1 * far, 0.18 + 0.03 * far},
                    new double[] {hx - 0.26, side * (0.84 - 0.02 * far), hz + 1.05 + 0.62 * far, 0.03}, horn,
                    pose.atLeast(RankLook.CHAMPION) ? 0.4 : 0, GOLD);
        }
    }
}
