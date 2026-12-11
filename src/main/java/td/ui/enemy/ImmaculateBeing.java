package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * A healer of white porcelain under a jade hood, its hands raised, a ring of gold
 * over its head. Each phase gives it another pair of arms, and hits craze it with cracks that mend in gold.
 */
final class ImmaculateBeing {

    private static final Color PORCELAIN = new Color(240, 243, 250);
    private static final Color GREY = new Color(188, 198, 218);
    private static final Color JADE = new Color(74, 190, 128);
    private static final Color JADE_DARK = new Color(32, 112, 80);
    static final Color GOLD = new Color(255, 201, 74);
    private static final Color DARK = new Color(14, 34, 28);
    private static final Color EYES = new Color(240, 255, 246);
    private static final int SIDES = 8;
    private static final int RING_SIDES = 12;
    /** How far into its fall its lotus has closed over it. */
    private static final double FOLDED = 0.25;
    private static final double HALO_UP = 3.75;
    /** How far aside and how high an arm's elbow is, and its hand. */
    private record Arm(double elbowOut, double elbowUp, double handOut, double handUp) {
    }

    /** By pair. */
    private static final List<Arm> ARMS = List.of(new Arm(0.95, 2.1, 0.7, 3.3), new Arm(1.3, 2.0, 1.45, 2.9), new Arm(1.25, 1.5, 1.75, 1.95));

    private ImmaculateBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.IMMACULATE, ImmaculateBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        BossPoses worn = BossPoses.numbered(pose.body());
        double sway = 0.05 * pose.step();
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch().skull(0.12, sway, 2.95, 0.34)
                .cage(0.5, 0.3, 0, sway, 2.35, 0, sway * 0.5, 1.2)
                .bone(0.1, 0, -0.45, 2.3, 0, 0.45, 2.3).bone(0.12, 0, 0, 1.2, 0, 0, 0.1);
        b.crag(0, 0, 0.1, 0.78, 1.45, 0.42, SIDES, PORCELAIN).crag(0, sway, 1.45, 0.42, 2.4, 0.56, SIDES, PORCELAIN)
                .crag(0, sway, 1.36, 0.47, 1.54, 0.47, SIDES, JADE_DARK)
                .crag(0, sway, 2.25, 0.62, 2.55, 0.34, SIDES, JADE);
        int pairs = pose.death() > FOLDED ? 0 : worn.phase() + 1;
        for (int pair = 0; pair < pairs; pair++) {
            for (int side = -1; side <= 1; side += 2) {
                arm(b, bones, pair, side, 0.35 * pose.cast() * (pair + 1) / 2);
            }
        }
        cracks(b, worn.number());
        b.limb(-0.1, sway, 3.2, 0.3, -0.35, sway, 3.6, 0.06, JADE);
        b.head(0.1, sway, 2.95, 0.48, JADE, Face.hooded(DARK, 0.6, Face.Eyes.glowing(0.13, 0.45, 0.1, EYES)));
        if (pairs > 0) {
            halo(b, sway, 0.62 + 0.18 * worn.phase());
        }
        return b.bones(bones.done()).shadow(0.9).sinking(pose.death());
    }

    private static void arm(BeingSketch b, BoneSketch bones, int pair, int side, double lift) {
        double elbow = side * ARMS.get(pair).elbowOut();
        double elbowUp = ARMS.get(pair).elbowUp();
        double hand = side * ARMS.get(pair).handOut();
        double handUp = ARMS.get(pair).handUp() + lift;
        b.limb(0, side * 0.45, 2.25, 0.17, -0.05, elbow, elbowUp, 0.13, pair == 0 ? PORCELAIN : GREY)
                .limb(-0.05, elbow, elbowUp, 0.13, 0.25, hand, handUp, 0.1, PORCELAIN)
                .ball(0.25, hand, handUp + 0.1, 0.17, PORCELAIN);
        bones.bone(0.08, 0, side * 0.45, 2.25, -0.05, elbow, elbowUp, 0.25, hand, handUp).hand(0.25, hand, handUp, 0.2, 0);
    }

    /** The ring of gold over its head. */
    private static void halo(BeingSketch b, double sway, double reach) {
        for (int i = 0; i < RING_SIDES; i++) {
            double from = EnemyEffects.TAU * i / RING_SIDES;
            double to = EnemyEffects.TAU * (i + 1) / RING_SIDES;
            b.limb(Math.cos(from) * reach, sway + Math.sin(from) * reach, HALO_UP, 0.07,
                    Math.cos(to) * reach, sway + Math.sin(to) * reach, HALO_UP, 0.07, GOLD);
        }
    }

    /** The first {@code count} cracks up its robe, all round it and filled with gold. */
    private static void cracks(BeingSketch b, int count) {
        for (int i = 0; i < count; i++) {
            double x = Math.cos(i * 2.4);
            double y = Math.sin(i * 2.4);
            double up = i % 3 * 0.25;
            b.mark(GOLD, 0.09, new double[] {x, y, 0.2}, 0.78 * x, 0.78 * y, 0.15 + up, 0.66 * x - 0.14 * y, 0.66 * y + 0.14 * x, 0.6 + up,
                    0.58 * x + 0.06 * y, 0.58 * y - 0.06 * x, 0.95 + up, 0.5 * x - 0.1 * y, 0.5 * y + 0.1 * x, 1.3 + up);
        }
    }
}
