package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Bone;
import td.ui.being.Face;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * A duellist in a wide hat and a split cape behind a long lit blade. Each phase
 * draws more blades: a second in its other hand, then a wheel of them behind it. Hits take the feather off its hat,
 * then the hat, then half its cape.
 */
final class UntouchableBeing {

    private static final Color COAT = new Color(0x6E2344);
    private static final Color CAPE = BossLooks.of(EnemyLook.UNTOUCHABLE).material().dark();
    private static final Color LINING = new Color(0x3A1228);
    private static final Color DARK = new Color(0x1E0A18);
    static final Color HAT = new Color(0x4A1830);
    private static final Color MASK = new Color(0xFBEBF0);
    private static final Color STEEL = new Color(0xFFE6EE);
    /** The blades of its wheel: how far round from straight behind each points. */
    private static final double[] WHEEL = {-1.35, -0.68, 0, 0.68, 1.35};
    private static final double HUB = -0.3;
    /** Those blades, a tone under the one in its hand. */
    private static final Color DULL = new Color(0xDC8FA9);
    /** Its hat, one dark mass whichever way the light comes. */
    private static final Color FELT = new Color(0x2C0B1C);

    private UntouchableBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.UNTOUCHABLE, UntouchableBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        // What falls is drawn where it fell, in two halves.
        if (pose.death() > 0) {
            return new BeingSketch().shadow(0.05).done();
        }
        if (UntouchablePoses.isSecond(pose.body())) {
            return UntouchableSecondBeing.drawn(pose);
        }
        BossPoses worn = BossPoses.numbered(pose.body());
        boolean last = worn.phase() >= 2;
        Color light = BossArt.lightOf(EnemyLook.UNTOUCHABLE, last);
        double step = pose.step();
        double up = 0.1 * Math.abs(step) + (last ? 0.5 : 0);
        BeingSketch b = new BeingSketch();
        legs(b, step, up);
        if (last) {
            wheel(b, up, light);
        }
        cape(b, worn, step, up, light);
        b.limb(-0.02, 0, 0.95 + up, 0.3, 0.04, 0, 1.75 + up, 0.36, COAT)
                .limb(0.1, -0.3, 1.25 + up, 0.06, 0.22, 0.26, 1.8 + up, 0.06, light);
        head(b, worn, up, light);
        arms(b, worn, pose.cast(), up, light);
        return b.bones(bones(worn, pose, up)).shadow(0.7).done();
    }

    private static List<Bone> bones(BossPoses worn, BeingPose pose, double up) {
        double cast = pose.cast();
        double z = 1.45 + up + 0.45 * cast;
        BoneSketch bones = new BoneSketch().skull(0.1, 0, 2.36 + up, 0.29).cage(0.36, 0.24, 0.03, 0, 1.5 + up, 0, 0, 0.75 + up)
                .bone(0.1, 0, -0.18, 0.7 + up, 0, 0.18, 0.7 + up).bone(0.1, 0.04, 0.34, 1.65 + up, 0.6 - 0.3 * cast, 0.42, z)
                .hand(0.6 - 0.3 * cast, 0.42, z, 0.22, 0);
        for (int side = -1; side <= 1; side += 2) {
            double out = 0.45 * pose.step() * side;
            bones.bone(0.1, 0, 0.16 * side, 0.7 + up, 0.12 + out * 0.5, 0.2 * side, 0.35 + up, 0.08 + out, 0.22 * side, 0.08 + up * 0.8);
        }
        if (worn.phase() >= 1) {
            bones.bone(0.1, 0.04, -0.34, 1.65 + up, 0.5, -0.6, z).hand(0.5, -0.6, z, 0.22, -0.4);
        } else {
            bones.bone(0.1, 0.04, -0.34, 1.65 + up, -0.3, -0.42, 1.2 + up);
        }
        if (worn.phase() >= 2) {
            // The blades nothing holds, an x-ray sees held.
            for (double round : WHEEL) {
                double x = -Math.cos(round);
                double y = Math.sin(round);
                bones.bone(0.08, 0, y * 0.2, 1.65 + up, HUB + x * 0.75, y * 0.75, 1.7 + up)
                        .hand(HUB + x * 0.75, y * 0.75, 1.7 + up, 0.3, Math.atan2(y, x));
            }
        }
        return bones.done();
    }

    private static void legs(BeingSketch b, double step, double up) {
        for (int side = -1; side <= 1; side += 2) {
            double out = 0.45 * step * side;
            b.limb(0, 0.16 * side, 1 + up, 0.17, 0.12 + out * 0.5, 0.2 * side, 0.5 + up, 0.13, DARK)
                    .limb(0.12 + out * 0.5, 0.2 * side, 0.5 + up, 0.13, 0.08 + out, 0.22 * side, 0.1 + up * 0.8, 0.13, COAT);
        }
    }

    /** Two panels from its shoulders out behind it, flying wider in each phase. */
    private static void cape(BeingSketch b, BossPoses worn, double step, double up, Color light) {
        double wide = 0.6 + 0.35 * worn.phase();
        double far = 1.25 + 0.2 * worn.phase();
        for (int side = -1; side <= 1; side += 2) {
            boolean torn = worn.wear() >= 3 && side > 0;
            double reach = torn ? 0.55 : 1;
            double sway = 0.12 * step * side;
            double[] neck = {-0.12, 0.08 * side, 1.9 + up};
            double[] shoulder = {-0.08, 0.42 * side, 1.75 + up};
            double[] tip = {-0.35 - far * reach, (wide * reach + 0.1) * side + sway, 0.45 + up};
            double[] hem = {-0.3 - far * 0.75 * reach, 0.06 * side + sway, 0.3 + up};
            b.facet(CAPE, false, -0.4, 0, 0, List.of(neck, shoulder, tip, hem));
            b.facet(LINING, false, -0.4, 0, 9, List.of(neck, shoulder, tip, hem));
            b.flow(shoulder[0], shoulder[1], shoulder[2], 0.03, tip[0], tip[1], tip[2], 0.05, light);
        }
    }

    private static void head(BeingSketch b, BossPoses worn, double up, Color light) {
        double z = 2.2 + up;
        b.head(0.1, 0, z, 0.36, MASK, Face.slit(DARK, 0.42, Face.Eyes.glowing(0.2, 0.42, 0.2, light)));
        boolean last = worn.phase() >= 2;
        if (last || worn.wear() >= 2) {
            // Its hair streams behind it as light does: once its hat is off, and in its last phase under it too.
            b.flow(-0.1, 0, z + 0.2, 0.2, -0.85, 0.1, z + 0.25, 0.03, light);
        }
        if (worn.wear() >= 2) {
            return;
        }
        double top = z + 0.22;
        // Level to the eye whichever way it faces, as from the side, so that its face shows under it.
        b.uprightBeam(-0.84, 0, top + 0.2, 0.94, 0, top + 0.32, 0.19, FELT)
                .flow(0.05, 0, top + 0.35, 0.46, 0.05, 0, top + 1.1, 0.32, FELT)
                .uprightBeam(-0.31, 0, top + 0.74, 0.41, 0, top + 0.79, 0.09, light);
        if (worn.wear() < 1) {
            b.flow(-0.1, 0.32, top + 0.15, 0.13, -0.75, 0.62, top + 0.55, 0.1, light)
                    .flow(-0.75, 0.62, top + 0.55, 0.1, -1.2, 0.5, top + 0.3, 0.02, light);
        }
    }

    /** The blade before it, raised as it takes its stance, and from its second phase one in its other hand. */
    private static void arms(BeingSketch b, BossPoses worn, double cast, double up, Color light) {
        double raised = 1.5 * cast;
        double z = 1.45 + up + raised * 0.3;
        b.limb(0.04, 0.36, 1.7 + up, 0.15, 0.6 - 0.3 * cast, 0.42, z, 0.11, COAT).lamp(0.66 - 0.3 * cast, 0.42, z, 0.15, light)
                .flow(0.66 - 0.3 * cast, 0.42, z, 0.09, 2.5 - 2 * cast, 0.3, z + 0.1 + raised * 1.6, 0.02, STEEL);
        if (worn.phase() >= 1) {
            b.limb(0.04, -0.36, 1.7 + up, 0.15, 0.5, -0.6, z, 0.11, COAT).lamp(0.56, -0.62, z, 0.15, light)
                    .flow(0.56, -0.62, z, 0.09, 1.9 - cast, -1.35, z + 0.1 + raised * 1.6, 0.02, STEEL);
        } else {
            b.limb(0.04, -0.36, 1.7 + up, 0.15, -0.3, -0.42, 1.3 + up, 0.11, COAT);
        }
    }

    /** Blades fanned out round its back, held by nothing. */
    private static void wheel(BeingSketch b, double up, Color light) {
        for (double round : WHEEL) {
            double x = -Math.cos(round);
            double y = Math.sin(round);
            double z = 1.7 + up;
            b.flow(HUB + x * 0.75, y * 0.75, z, 0.11, HUB + x * 2.5, y * 2.5, z + 0.5, 0.02, DULL)
                    .lamp(HUB + x * 0.75, y * 0.75, z, 0.17, light);
        }
    }
}
