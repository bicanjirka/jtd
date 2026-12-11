package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;

import java.awt.Color;
import java.util.List;
import java.util.Map;

/**
 * The Templar's boss, the Vigil: a paladin in a crested great helm and broad ivory plates, its sword held up before it,
 * its cloak behind. Hits take the plates off the dark mail under them; as a martyr it has none left and runs with its
 * hand held high, and it kneels over its planted sword.
 */
final class VigilBeing {

    private static final Color IVORY = new Color(240, 234, 218);
    private static final Color SHADE = new Color(176, 168, 152);
    private static final Color MAIL = new Color(72, 70, 98);
    private static final Color MAIL_DARK = new Color(44, 42, 64);
    private static final Color CLOAK = new Color(40, 50, 112);
    private static final Color CLOAK_DARK = new Color(26, 32, 78);
    private static final Color CLOAK_LIT = new Color(74, 92, 176);
    private static final Color STEEL = new Color(224, 228, 240);
    private static final Color STEEL_SHADE = new Color(136, 142, 166);
    private static final Color VISOR = new Color(24, 22, 38);
    private static final Color EYES = new Color(255, 246, 214);
    /** After how much damage each of its plates comes off. */
    private static final int LEFT_SHOULDER = 2;
    private static final int CREST = 3;
    private static final int BREAST = 5;
    private static final int RIGHT_SHOULDER = 6;
    private static final int HELM = 7;
    /** How far round to its left its shield is turned. */
    private static final double SHIELD_TURN = Math.toRadians(58);
    private static final int SIDES = 8;

    private VigilBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.VIGIL, VigilBeing::drawn);
    }

    private static Being drawn(BeingPose pose) {
        VigilPoses worn = VigilPoses.numbered(pose.phase());
        BeingSketch b = new BeingSketch();
        if (worn.kneels()) {
            kneeling(b);
        } else if (worn.isMartyr()) {
            running(b, pose.step());
        } else {
            standing(b, pose.step(), worn.worn().number());
        }
        return b.shadow(1.1).sinking(pose.death());
    }

    private static void standing(BeingSketch b, double step, int damage) {
        double sway = 0.06 * step;
        b.ball(0.2 + 0.3 * step, 0.36, 0.18, 0.24, MAIL_DARK).ball(0.2 - 0.3 * step, -0.36, 0.18, 0.24, MAIL_DARK);
        cloak(b, sway, 1.7, 1.1);
        b.crag(0, 0, 0.2, 0.72, 1.2, 0.5, SIDES, damage >= BREAST ? MAIL : IVORY);
        b.crag(0, sway, 1.1, 0.56, 1.7, 0.66, SIDES, damage >= BREAST ? MAIL : SHADE);
        if (damage < LEFT_SHOULDER) {
            b.crag(-0.02, 0.84 + sway, 1.2, 0.5, 1.95, 0.24, 6, IVORY);
        } else {
            b.ball(-0.02, 0.72 + sway, 1.5, 0.3, MAIL);
        }
        if (damage < RIGHT_SHOULDER) {
            b.crag(-0.02, -0.84 + sway, 1.2, 0.5, 1.95, 0.24, 6, IVORY);
        } else {
            b.ball(-0.02, -0.72 + sway, 1.5, 0.3, MAIL);
        }
        shield(b, sway, damage);
        sword(b, 0.72, -0.62 + sway, 0.9, 3.5);
        b.ball(0.66, -0.6 + sway, 1.2, 0.17, SHADE);
        helm(b, sway, damage);
        BoneSketch bones = trunk(0.04, sway, 2.42, 0, sway, 1.3, 0, 0, 0.35);
        bones.bone(0.1, 0, -0.5 + sway, 1.6, 0.2, -0.9 + sway, 1.25, 0.62, -0.62 + sway, 1.2).hand(0.66, -0.6 + sway, 1.2, 0.18, 0)
                .bone(0.1, 0, 0.5 + sway, 1.6, 0.05, 0.9 + sway, 1.25, 0.5, 0.8 + sway, 1.1).hand(0.5, 0.8 + sway, 1.1, 0.2, 0.8);
        b.bones(legs(bones, 0.2 + 0.3 * step, 0.2 - 0.3 * step).done());
    }

    /** A skull, and under it a ribcage along {@code spine}, neck to hips. */
    private static BoneSketch trunk(double x, double y, double z, double... spine) {
        return new BoneSketch().skull(x, y, z, 0.33).cage(0.5, 0.38, spine)
                .bone(0.11, spine[0], spine[1] - 0.5, spine[2] + 0.1, spine[0], spine[1] + 0.5, spine[2] + 0.1)
                .bone(0.12, spine[3], -0.26, spine[5], spine[3], 0.26, spine[5]);
    }

    private static BoneSketch legs(BoneSketch bones, double right, double left) {
        return bones.bone(0.12, 0, 0.26, 0.35, right * 0.7, 0.36, 0.2, right, 0.36, 0)
                .bone(0.12, 0, -0.26, 0.35, left * 0.7, -0.36, 0.2, left, -0.36, 0);
    }

    private static void helm(BeingSketch b, double sway, int damage) {
        double y = sway * 1.3;
        Color helm = damage >= HELM ? MAIL : IVORY;
        b.crag(0.04, y, 1.75, 0.38, 2.5, 0.46, SIDES, helm).crag(0.04, y, 2.5, 0.46, 2.72, 0.24, SIDES, helm);
        cross(b, 0.04, y, 2.1);
        if (damage < CREST) {
            b.limb(0.2, y, 2.74, 0.13, -0.3, y, 3.1, 0.19, CLOAK_LIT).limb(-0.3, y, 3.1, 0.19, -0.95, y * 2, 2.9, 0.05, CLOAK_LIT);
        }
    }

    /** The slits of its helm, a cross its eyes burn through. */
    private static void cross(BeingSketch b, double x, double y, double z) {
        double[] out = {1, 0, 0.15};
        double front = x + 0.42;
        b.mark(VISOR, 0.2, out, front, y - 0.3, z + 0.16, front + 0.03, y, z + 0.16, front, y + 0.3, z + 0.16)
                .mark(VISOR, 0.16, out, front, y, z + 0.24, front, y, z - 0.3)
                .mark(EYES, 0.09, out, front + 0.01, y - 0.25, z + 0.16, front + 0.04, y, z + 0.16, front + 0.01, y + 0.25, z + 0.16)
                .mark(EYES, 0.06, out, front + 0.01, y, z + 0.16, front + 0.01, y, z - 0.22);
    }

    /** Its cloak, spreading behind it: {@code length} long and {@code wide} at its hem. */
    private static void cloak(BeingSketch b, double sway, double length, double wide) {
        double[][] hem = {{-length * 0.85, -wide, 0.12}, {-length, -wide * 0.35 + sway, 0.1}, {-length * 0.92, wide * 0.3 + sway, 0.1},
            {-length * 0.85, wide, 0.12}};
        double[][] neck = {{-0.2, -0.5, 1.7}, {-0.34, -0.17, 1.8}, {-0.34, 0.17, 1.8}, {-0.2, 0.5, 1.7}};
        for (int i = 0; i + 1 < hem.length; i++) {
            b.facet(i == 1 ? CLOAK : CLOAK_DARK, false, 1, 0, 0, List.of(hem[i], hem[i + 1], neck[i + 1], neck[i]));
        }
    }

    /** Its shield on its left arm, turned out from it, a cross on it; the first hits break its foot off. */
    private static void shield(BeingSketch b, double y, int damage) {
        b.turned(SHIELD_TURN, inner -> {
            double x = 0.98;
            double low = damage >= LEFT_SHOULDER ? 0.75 : 0.1;
            inner.facet(damage >= LEFT_SHOULDER ? SHADE : IVORY, false, 0, y, 0.8, List.of(new double[] {x, y - 0.5, 1.75},
                    new double[] {x, y + 0.5, 1.75}, new double[] {x + 0.12, y + 0.42, 0.8}, new double[] {x + 0.16, y, low},
                    new double[] {x + 0.12, y - 0.42, 0.8}));
            double[] out = {1, 0, 0.1};
            inner.mark(CLOAK, 0.16, out, x + 0.04, y, 1.65, x + 0.14, y, low + 0.2)
                    .mark(CLOAK, 0.16, out, x + 0.07, y - 0.36, 1.25, x + 0.07, y + 0.36, 1.25);
        });
    }

    /** Its sword upright, from {@code low} to {@code high}. */
    private static void sword(BeingSketch b, double x, double y, double low, double high) {
        b.limb(x, y, low, 0.06, x, y, low + 0.4, 0.06, MAIL_DARK)
                .limb(x, y - 0.28, low + 0.42, 0.07, x, y + 0.28, low + 0.42, 0.07, SHADE)
                .limb(x, y, low + 0.45, 0.12, x, y, high, 0.03, STEEL)
                .flow(x + 0.04, y, low + 0.5, 0.05, x + 0.04, y, high - 0.1, 0.02, Color.WHITE);
    }

    private static void running(BeingSketch b, double step) {
        double sway = 0.1 * step;
        double lean = 0.3;
        b.limb(0, 0.26, 0.9, 0.2, 0.1 + 0.6 * step, 0.3, 0.16, 0.2, MAIL_DARK)
                .limb(0, -0.26, 0.9, 0.2, 0.1 - 0.6 * step, -0.3, 0.16, 0.2, MAIL_DARK);
        cloak(b, sway * 2, 1.9 + 0.1 * step, 0.7);
        b.crag(lean * 0.4, 0, 0.7, 0.5, 1.2, 0.42, SIDES, MAIL_DARK);
        b.crag(lean * 0.8, sway, 1.1, 0.42, 1.75, 0.58, SIDES, MAIL);
        b.ball(lean * 0.8, 0.62 + sway, 1.6, 0.27, MAIL).ball(lean * 0.8, -0.62 + sway, 1.6, 0.27, MAIL);
        // The hand it holds its flame up in.
        b.limb(lean, -0.6 + sway, 1.65, 0.17, 0.05, -0.12, VigilPoses.HAND_UP - 0.25, 0.14, MAIL)
                .limb(0.02, -0.08, VigilPoses.HAND_UP - 0.2, 0.12, 0, 0, VigilPoses.HAND_UP, 0.1, IVORY)
                .limb(lean, 0.62 + sway, 1.6, 0.16, -0.25, 0.75, 1, 0.13, MAIL);
        b.limb(-0.2, 0.78, 1, 0.08, -1.3, 1, 0.35, 0.03, STEEL).limb(-0.16, 0.56, 1.02, 0.06, -0.2, 0.98, 1.02, 0.06, SHADE);
        BoneSketch bones = trunk(lean + 0.18, sway * 1.2, 2.25, lean * 0.6, sway, 1.4, lean * 0.2, 0, 0.5);
        bones.bone(0.1, lean, -0.5 + sway, 1.6, 0.15, -0.4 + sway, 2.2, 0, 0, VigilPoses.HAND_UP - 0.1)
                .hand(0, 0, VigilPoses.HAND_UP - 0.1, 0.2, -1.5).bone(0.1, lean, 0.5 + sway, 1.6, 0.1, 0.8 + sway, 1.2, -0.25, 0.75, 1);
        b.bones(legs(bones, 0.1 + 0.6 * step, 0.1 - 0.6 * step).done());
        b.head(lean + 0.16, sway * 1.2, 2.1, 0.44, MAIL_DARK, Face.hooded(VISOR, 0.62, Face.Eyes.glowing(0.12, 0.42, 0.3, EYES)));
    }

    private static void kneeling(BeingSketch b) {
        cloak(b, 0, 1.45, 1);
        b.ball(0.35, 0.36, 0.4, 0.26, MAIL_DARK).ball(-0.1, -0.36, 0.2, 0.28, MAIL_DARK);
        b.crag(0, 0, 0.15, 0.62, 0.7, 0.46, SIDES, MAIL_DARK);
        b.crag(0.06, 0, 0.6, 0.42, 1.2, 0.56, SIDES, MAIL);
        b.ball(0.06, 0.6, 1.1, 0.27, MAIL).ball(0.06, -0.6, 1.1, 0.27, MAIL);
        double x = 0.86;
        b.limb(x, 0, 0, 0.05, x, 0, 1.35, 0.11, STEEL).limb(x, -0.34, 1.4, 0.08, x, 0.34, 1.4, 0.08, IVORY)
                .limb(x, 0, 1.4, 0.07, x, 0, 1.9, 0.07, SHADE).ball(x, 0, 1.95, 0.12, IVORY);
        b.limb(0.06, 0.6, 1.1, 0.16, x - 0.05, 0.08, 1.6, 0.12, MAIL).limb(0.06, -0.6, 1.1, 0.16, x - 0.05, -0.08, 1.6, 0.12, MAIL);
        BoneSketch bones = trunk(0.3, 0, 1.6, 0.1, 0, 0.8, 0, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            bones.bone(0.1, 0.06, side * 0.5, 1.15, 0.45, side * 0.62, 1.1, x - 0.05, side * 0.08, 1.55);
        }
        b.bones(bones.bone(0.12, 0, 0.26, 0.4, 0.5, 0.4, 0.5, 0.4, 0.4, 0).bone(0.12, 0, -0.26, 0.4, 0.1, -0.5, 0.1, -0.4, -0.4, 0.05).done());
        b.head(0.34, 0, 1.45, 0.42, MAIL_DARK, Face.hooded(VISOR, 0.5, Face.Eyes.glowing(0.09, 0.4, -0.1, EYES)));
    }
}
