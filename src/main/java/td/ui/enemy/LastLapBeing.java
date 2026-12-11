package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.Map;

/**
 * A runner. On its first lap it is hooded and bent forward in its cloak; on its second the
 * cloak is gone and it is all limbs, bent double; on its last it goes on all fours, a black beast with its spine alight.
 */
final class LastLapBeing {

    private static final Color HOOD = BossLooks.of(EnemyLook.LAST_LAP).material().lit();
    private static final Color CLOAK = new Color(0xB7A136);
    private static final Color SHADE = new Color(0x8A7826);
    private static final Color FLESH = new Color(0x1F6E76);
    private static final Color DEEP = new Color(0x12444E);
    private static final Color PITCH = BossLooks.of(EnemyLook.LAST_LAP).dark();
    static final Color LIT = new Color(0x2EE6D6);
    static final Color HOT = new Color(0xE8FFFB);
    private static final Color EYES = new Color(0xFFF4D4);

    private LastLapBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.LAST_LAP, LastLapBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        // What falls is drawn where it tumbles to.
        if (pose.death() > 0) {
            return new BeingSketch().shadow(0.05).done();
        }
        return switch (pose.body()) {
            case 0 -> cloaked(pose.step());
            case 1 -> bare(pose.step());
            default -> beast(2 * Math.PI * pose.gait());
        };
    }

    private static Being cloaked(double step) {
        double up = 0.1 * Math.abs(step);
        double sway = 0.14 * step;
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        sprinter(b, bones, step, 0.45, 1.15, 1.7 + up, DEEP, FLESH);
        b.limb(0.5, 0, 1.75 + up, 0.46, -0.5, 0.1 + sway, 1.35 + up, 0.5, CLOAK)
                .limb(-0.4, 0.1 + sway, 1.35 + up, 0.46, -1.35, 0.3 + sway, 0.75 + up, 0.12, CLOAK)
                .limb(-0.35, -0.2, 1.3 + up, 0.36, -0.95, -0.42 + sway, 0.7 + up, 0.1, SHADE)
                .limb(0.6, 0, 2.12 + up, 0.34, -0.35, -0.12 + sway, 2.4 + up, 0.04, HOOD)
                .head(0.78, 0, 1.98 + up, 0.5, HOOD, Face.hooded(PITCH, 0.62, Face.Eyes.glowing(0.15, 0.48, 0.28, EYES)));
        return b.grow(0, 1.12, 0).bones(trunk(bones, -0.4, 1.1 + up, 0.5, 1.75 + up, 0.8, 1.98 + up).grown(1.12).done()).shadow(0.8).done();
    }

    private static Being bare(double step) {
        double up = 0.16 * Math.abs(step);
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        sprinter(b, bones, step, 0.75, 1.5, 2.05 + up, DEEP, FLESH);
        b.limb(-0.55, 0, 1.5 + up, 0.24, 0.1, 0, 1.75 + up, 0.22, DEEP).limb(0.1, 0, 1.8 + up, 0.26, 0.75, 0, 2.05 + up, 0.46, FLESH)
                .limb(0.95, 0.1, 2.35 + up, 0.24, 0.6, -0.3, 2.35 + up, 0.2, HOOD)
                .flow(-0.65, 0, 1.75 + up, 0.03, 0.55, 0, 2.5 + up, 0.09, LIT);
        for (int i = 0; i < 3; i++) {
            double x = 0.4 - 0.32 * i;
            b.flow(x, 0, 2.3 + up - 0.2 * i, 0.05, x - 0.45, 0, 2.65 + up - 0.16 * i, 0.01, LIT);
        }
        b.limb(1.0, 0, 2.3 + up, 0.3, 1.45, 0, 2.1 + up, 0.22, DEEP)
                .head(1.25, 0, 2.25 + up, 0.38, DEEP, Face.bare(Face.Eyes.glowing(0.17, 0.6, 0.4, HOT)));
        return b.grow(0, 1.15, 0).bones(trunk(bones, -0.55, 1.5 + up, 0.75, 2.05 + up, 1.3, 2.25 + up).grown(1.15).done()).shadow(0.9).done();
    }

    /** {@code round} its stride, in radians: it gathers its limbs under it and flings them out. */
    private static Being beast(double round) {
        double flung = Math.cos(round);
        double up = 0.25 * (0.5 + 0.5 * flung);
        double back = 1.5 + up - 0.22 * flung;
        double shoulder = 0.9 + 0.12 * flung;
        double hip = -1.0 - 0.12 * flung;
        BeingSketch b = new BeingSketch();
        BoneSketch bones = new BoneSketch();
        for (int side = -1; side <= 1; side += 2) {
            double late = Math.cos(round - 0.5 * side);
            double fore = shoulder + 0.4 + 1.0 * late;
            double hind = hip - 0.15 - 0.9 * Math.cos(round + 0.4 * side);
            paw(b, bones, new double[] {shoulder, 0.42 * side, 1.3 + up}, new double[] {(shoulder + fore) / 2 - 0.15, 0.86 * side, 0.85 + up},
                    new double[] {fore, 0.78 * side, 0.12 + 0.35 * Math.max(0, late)}, 0.27);
            paw(b, bones, new double[] {hip, 0.36 * side, 1.25 + up}, new double[] {(hip + hind) / 2 + 0.35, 0.78 * side, 0.8 + up},
                    new double[] {hind, 0.7 * side, 0.12 + 0.35 * Math.max(0, -late)}, 0.28);
        }
        b.limb(hip, 0, 1.3 + up, 0.3, -0.05, 0, back, 0.32, PITCH).limb(-0.05, 0, back, 0.34, shoulder, 0, 1.5 + up, 0.52, PITCH);
        b.flow(hip - 0.2, 0, 1.56 + up, 0.04, -0.05, 0, back + 0.32, 0.12, LIT)
                .flow(-0.05, 0, back + 0.32, 0.12, shoulder + 0.15, 0, 2.02 + up, 0.15, HOT);
        for (int i = 0; i < 5; i++) {
            double x = shoulder + 0.1 - i * 0.44;
            double z = 2.0 + up - 0.09 * i;
            b.flow(x, 0, z, 0.15 - 0.015 * i, x - 0.75 + 0.06 * i, i % 2 == 0 ? 0.28 : -0.28, z + 0.5, 0.01, i < 2 ? HOT : LIT);
        }
        double hx = shoulder + 0.75;
        double hz = 1.4 + up;
        b.limb(shoulder + 0.25, 0, 1.55 + up, 0.36, hx, 0, hz + 0.1, 0.36, PITCH)
                .limb(hx + 0.1, 0, hz + 0.06, 0.3, hx + 0.62, 0, hz - 0.1, 0.17, PITCH)
                .limb(hx, 0, hz - 0.2, 0.16, hx + 0.5, 0, hz - 0.46, 0.08, PITCH)
                .flow(hx + 0.1, 0, hz - 0.18, 0.1, hx + 0.52, 0, hz - 0.26, 0.05, HOT)
                .ball(hx, 0, hz + 0.12, 0.37, PITCH).flow(hx + 0.3, 0.2, hz + 0.46, 0.11, hx - 0.05, 0.36, hz + 0.56, 0.03, HOT)
                .flow(hx + 0.3, -0.2, hz + 0.46, 0.11, hx - 0.05, -0.36, hz + 0.56, 0.03, HOT);
        bones.skull(hx, 0, hz + 0.1, 0.34).cage(0.4, 0.2, shoulder, 0, 1.5 + up, -0.05, 0, back, hip, 0, 1.3 + up);
        return b.grow(0, 1.12, 0).bones(bones.grown(1.12).done()).shadow(1.0).done();
    }

    /** Limbs of one running on two, its legs {@code reach} and its arms {@code swing} far, its shoulders {@code high}. */
    private static void sprinter(BeingSketch b, BoneSketch bones, double step, double swing, double reach, double high, Color far, Color near) {
        for (int side = -1; side <= 1; side += 2) {
            double out = step * side;
            double foot = -0.25 + reach * 0.85 * out;
            double lifted = 0.1 + 0.55 * Math.max(0, -out);
            double[] toe = {foot, 0.34 * side, lifted};
            limb(b, bones, new double[] {-0.45, 0.22 * side, high - 0.55}, new double[] {foot * 0.4 + 0.35, 0.44 * side, high * 0.36 + lifted * 0.4},
                    toe, 0.24, far);
            b.limb(toe[0], toe[1], toe[2], 0.1, toe[0] + 0.34, toe[1], Math.max(0.06, toe[2] - 0.05), 0.06, near);
            double[] hand = {0.1 - (0.55 + swing) * out, (0.62 + 0.3 * swing) * side, high - 0.75 + 0.35 * Math.max(0, -out)};
            limb(b, bones, new double[] {0.5, 0.42 * side, high}, new double[] {0.05 - 0.4 * out, (0.75 + 0.25 * swing) * side, high - 0.4}, hand,
                    0.18, near);
            bones.hand(hand[0], hand[1], hand[2], 0.22, 0);
        }
    }

    /** A limb it runs on, ending in claws. */
    private static void paw(BeingSketch b, BoneSketch bones, double[] from, double[] joint, double[] end, double wide) {
        limb(b, bones, from, joint, end, wide, PITCH);
        for (int claw = -1; claw <= 1; claw++) {
            b.flow(end[0], end[1], end[2], 0.07, end[0] + 0.36, end[1] + claw * 0.16, Math.max(0.03, end[2] - 0.06), 0.01, LIT);
        }
        bones.hand(end[0], end[1], end[2], 0.26, 0);
    }

    /** A limb {@code wide} where it joins the body, tapering over its joint to where it ends. */
    private static void limb(BeingSketch b, BoneSketch bones, double[] from, double[] joint, double[] end, double wide, Color color) {
        b.limb(from[0], from[1], from[2], wide, joint[0], joint[1], joint[2], wide * 0.7, color)
                .limb(joint[0], joint[1], joint[2], wide * 0.7, end[0], end[1], end[2], wide * 0.35, color);
        bones.bone(0.1, joined(from, joint, end));
    }

    private static BoneSketch trunk(BoneSketch bones, double hipX, double hipZ, double neckX, double neckZ, double headX, double headZ) {
        return bones.skull(headX, 0, headZ, 0.32).cage(0.36, 0.2, neckX, 0, neckZ, hipX, 0, hipZ);
    }

    private static double[] joined(double[] a, double[] b, double[] c) {
        return new double[] {a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2]};
    }
}
