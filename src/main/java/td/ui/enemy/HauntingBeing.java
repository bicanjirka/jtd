package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.paint.BossLooks;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * A tall hood and shroud with nobody in them, and the small ones that rise for it. It comes
 * closed, then opens on one cold lamp, and goes to its end in strips, the lamp burning through where the cloth is gone.
 */
final class HauntingBeing {

    private static final Color LAMP = new Color(0xE9FFF4);
    private static final Color FLAME = BossLooks.of(EnemyLook.HAUNTING).lastLight();
    private static final int CLOSED = 0;
    private static final int TORN = 3;
    private static final double GROWN = 1.14;
    private static final double TALL = 1.3;

    private HauntingBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.HAUNTING, HauntingBeing::drawn, EnemyLook.SHADE, HauntingBeing::shade);
    }

    private static Being drawn(BeingPose pose) {
        int stage = pose.body();
        double gone = pose.death();
        double sway = 0.14 * pose.step();
        double up = stage == CLOSED ? 2.3 : 2.75;
        double size = stage == CLOSED ? 0.84 : 0.98;
        double wide = stage == CLOSED ? 0.76 : 0.92;
        BeingSketch b = new BeingSketch();
        HauntingShroud shroud = new HauntingShroud(b, TALL * (1 - 0.9 * gone), 1 + 0.35 * gone);
        shroud.tail(sway, stage == CLOSED ? 1.4 : 2.0, wide);
        if (stage == TORN) {
            shroud.strips(sway);
            shroud.arms(sway, up - 0.1);
            if (gone == 0) {
                shroud.cowl(sway * 0.4, up, size);
            }
        } else {
            shroud.skirt(sway * 0.5, 0.35, wide, 1.8, wide * 0.6);
            shroud.mantle(1.75, wide * 0.62, up + 0.3);
            shroud.sleeves(stage == CLOSED ? 0 : 0.6, sway, up - 0.1);
            shroud.hood(sway * 0.4, up, size, stage == CLOSED ? 0.3 : 0.95);
        }
        if (stage == TORN && gone == 0) {
            flame(b, sway, TALL * up, TALL * size);
        } else if (stage != CLOSED && gone == 0) {
            double z = TALL * (up + 0.74 * size);
            b.lamp(0.6, sway * 0.4, z, 0.2, LAMP).flow(0.6, sway * 0.4, z, 0.17, 0.5, sway * 0.4, z + 0.6, 0.02, LAMP).halo(0.6, sway * 0.4, z, 1, LAMP, 0.6);
        }
        double grown = stage == TORN ? GROWN : 1;
        return b.grow(0, grown, 0).bones(gone > 0 ? new BoneSketch().done() : bones(stage, sway, TALL * up, TALL * size).grown(grown).done())
                .shadow(0.85).hover(0.22 * (1 - gone)).done();
    }

    /** Its lamp burning free in the hood's mouth, the hood {@code size} tall from {@code up}. */
    private static void flame(BeingSketch b, double sway, double up, double size) {
        double y = sway * 0.4;
        b.flow(0.12, y, up + 0.7 * size, 0.19, 0.12, y - sway * 0.5, up + 1.32 * size, 0.02, FLAME)
                .flow(0.12, y, up + 0.7 * size, 0.19, 0.12, y, up + 0.46 * size, 0.04, FLAME)
                .flow(0.22, y, up + 0.72 * size, 0.09, 0.22, y - sway * 0.3, up + 1.0 * size, 0.02, LAMP);
    }

    /** Nothing under the ribs, however far the shroud reaches. */
    private static BoneSketch bones(int stage, double sway, double up, double size) {
        BoneSketch bones = new BoneSketch().skull(0.25, sway * 0.4, up + 0.75 * size, 0.55).cage(0.55, 0.12, 0, 0, up, -0.1, sway * 0.4, 0.9);
        double reach = stage == CLOSED ? 0.25 : 1.0;
        for (int side = -1; side <= 1; side += 2) {
            if (stage == TORN) {
                bones.shaft(0.16, 0.07, 0, 0.6 * side, up - 0.1, 0, 1.1 * side, up - 1.75, 0.48, 1.18 * side, up - 2.4);
                continue;
            }
            bones.shaft(0.16, 0.07, 0, 0.6 * side, up - 0.1, reach, (stage == CLOSED ? 0.95 : 1.4) * side, stage == CLOSED ? 0.9 : up - 0.3);
        }
        return bones;
    }

    /** A small one, a hood and the rag it trails. */
    private static Being shade(BeingPose pose) {
        double gone = pose.death();
        double sway = 0.16 * pose.step();
        BeingSketch b = new BeingSketch();
        HauntingShroud shroud = new HauntingShroud(b, 1.2 * (1 - 0.85 * gone), 1 + 0.3 * gone);
        shroud.tail(sway, pose.atLeast(RankLook.VETERAN) ? 2.2 : 1.6, 0.8);
        shroud.skirt(sway * 0.5, 0.3, 0.8, 1.25, 0.6);
        if (pose.atLeast(RankLook.ELITE)) {
            shroud.sleeves(0.6, sway, 1.3);
        }
        shroud.hood(sway * 0.4, 0.95, 1.1, 0.95);
        if (pose.atLeast(RankLook.CHAMPION) && gone == 0) {
            b.lamp(0.6, 0, 1.75, 0.25, LAMP).halo(0.6, 0, 1.75, 0.8, LAMP, 0.4);
        }
        if (gone == 0) {
            b.bones(new BoneSketch().skull(0.3, sway * 0.4, 1.75, 0.5).cage(0.36, 0.08, -0.05, 0, 1.2, -0.15, sway * 0.5, 0.1).done());
        }
        return b.grow(0, 1.08, 0).shadow(0.7 * (1 - 0.5 * gone)).hover(0.25 * (1 - gone)).done();
    }
}
