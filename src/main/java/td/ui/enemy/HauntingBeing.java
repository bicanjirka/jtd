package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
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
    private static final double TALL = HauntingPoses.TALL;
    private static final Color SHADE_CLOTH = new Color(0xAEC6B9);
    private static final Color SHADE_RAG = new Color(0x7C9C8F);
    private static final Color SHADE_DARK = new Color(0x14241F);
    private static final Color GOLD = new Color(0xE8B84A);

    private HauntingBeing() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(EnemyLook.HAUNTING, HauntingBeing::drawn, EnemyLook.SHADE, HauntingBeing::shade);
    }

    private static Being drawn(BeingPose pose) {
        // What falls is drawn where it fell, cloth and hood each on its own way down.
        if (pose.death() > 0) {
            return new BeingSketch().shadow(0.05).done();
        }
        return switch (HauntingPoses.part(pose.body())) {
            case WHOLE -> whole(pose);
            case ROBE -> {
                BeingSketch b = new BeingSketch();
                robe(new HauntingShroud(b, TALL, 1), pose.body(), 0);
                yield b.grow(0, HauntingPoses.grown(pose.body()), 0).shadow(0.05).done();
            }
            case HOOD -> {
                BeingSketch b = new BeingSketch();
                hood(new HauntingShroud(b, TALL, 1), pose.body(), 0, 0);
                yield b.grow(0, HauntingPoses.grown(pose.body()), 0).shadow(0.05).done();
            }
        };
    }

    private static Being whole(BeingPose pose) {
        int body = pose.body();
        double sway = 0.14 * pose.step();
        double up = HauntingPoses.hoodUp(body);
        double size = HauntingPoses.hoodSize(body);
        BeingSketch b = new BeingSketch();
        HauntingShroud shroud = new HauntingShroud(b, TALL, 1);
        robe(shroud, body, sway);
        hood(shroud, body, sway, up);
        if (HauntingPoses.isTorn(body)) {
            flame(b, sway, TALL * up, TALL * size);
        } else if (!HauntingPoses.isClosed(body)) {
            double z = TALL * (up + 0.74 * size);
            b.lamp(0.6, sway * 0.4, z, 0.2, LAMP).flow(0.6, sway * 0.4, z, 0.17, 0.5, sway * 0.4, z + 0.6, 0.02, LAMP).halo(0.6, sway * 0.4, z, 1, LAMP, 0.6);
        }
        double grown = HauntingPoses.grown(body);
        return b.grow(0, grown, 0).bones(bones(body, sway, TALL * up, TALL * size).grown(grown).done())
                .shadow(0.85).hover(HauntingPoses.HOVER).done();
    }

    /** All its cloth but the hood. */
    private static void robe(HauntingShroud shroud, int body, double sway) {
        boolean closed = HauntingPoses.isClosed(body);
        double up = HauntingPoses.hoodUp(body);
        double wide = closed ? 0.76 : 0.92;
        shroud.tail(sway, closed ? 1.4 : 2.0, wide);
        if (HauntingPoses.isTorn(body)) {
            shroud.strips(sway);
            shroud.arms(sway, up - 0.1);
            return;
        }
        shroud.skirt(sway * 0.5, 0.35, wide, 1.8, wide * 0.6);
        shroud.mantle(1.75, wide * 0.62, up + 0.3);
        shroud.sleeves(closed ? 0 : 0.6, sway, up - 0.1);
    }

    /** Its hood, its foot at {@code up}. */
    private static void hood(HauntingShroud shroud, int body, double sway, double up) {
        double size = HauntingPoses.hoodSize(body);
        if (HauntingPoses.isTorn(body)) {
            shroud.cowl(sway * 0.4, up, size);
        } else {
            shroud.hood(sway * 0.4, up, size, HauntingPoses.isClosed(body) ? 0.3 : 0.95);
        }
    }

    /** Its lamp burning free in the hood's mouth, the hood {@code size} tall from {@code up}. */
    private static void flame(BeingSketch b, double sway, double up, double size) {
        double y = sway * 0.4;
        b.flow(0.12, y, up + 0.7 * size, 0.19, 0.12, y - sway * 0.5, up + 1.32 * size, 0.02, FLAME)
                .flow(0.12, y, up + 0.7 * size, 0.19, 0.12, y, up + 0.46 * size, 0.04, FLAME)
                .flow(0.22, y, up + 0.72 * size, 0.09, 0.22, y - sway * 0.3, up + 1.0 * size, 0.02, LAMP);
    }

    /** Nothing under the ribs, however far the shroud reaches. */
    private static BoneSketch bones(int body, double sway, double up, double size) {
        BoneSketch bones = new BoneSketch().skull(0.25, sway * 0.4, up + 0.75 * size, 0.55).cage(0.55, 0.12, 0, 0, up, -0.1, sway * 0.4, 0.9);
        boolean closed = HauntingPoses.isClosed(body);
        double reach = closed ? 0.25 : 1.0;
        for (int side = -1; side <= 1; side += 2) {
            if (HauntingPoses.isTorn(body)) {
                bones.shaft(0.16, 0.07, 0, 0.6 * side, up - 0.1, 0, 1.1 * side, up - 1.75, 0.48, 1.18 * side, up - 2.4);
                continue;
            }
            bones.shaft(0.16, 0.07, 0, 0.6 * side, up - 0.1, reach, (closed ? 0.95 : 1.4) * side, closed ? 0.9 : up - 0.3);
        }
        return bones;
    }

    /**
     * A small one: a soft round hood with two pale eyes in its dark, drawn out behind into one long rag, no hem and no feet.
     * Its rank grows its cloth: a second rag, then a cape round its shoulders, then sleeves held out before
     * it, a Champion's with gold cuffs. As it dies it thins and sinks.
     */
    private static Being shade(BeingPose pose) {
        double thin = 1 - 0.55 * pose.death();
        double low = 0.5 * pose.death();
        double sway = Math.sin(pose.phase(1));
        double lag = Math.sin(pose.phase(1) - 1.2);
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        b.seated(0, 0, 0.7, on -> {
            double far = pose.ranked(0.95, 1.15, 1.25, 1.3, 1.35);
            if (pose.atLeast(RankLook.SOLDIER)) {
                for (int side = -1; side <= 1; side += 2) {
                    on.bend(new double[] {-0.05, side * 0.34, 0.5 - low, 0.36 * thin}, new double[] {-0.42, side * 0.4 + 0.08 * lag, 0.1 - low, 0.24 * thin},
                            new double[] {-0.6 * far, side * 0.5 - 0.18 * lag, -0.55 - low, 0.03}, SHADE_RAG, 0, SHADE_RAG);
                }
            }
            on.bend(new double[] {0, 0, 0.72 - low, 0.56 * thin}, new double[] {-0.38, 0.1 * sway, 0.22 - low, 0.4 * thin},
                    new double[] {-far, -0.24 * sway, -0.35 - low, 0.03}, SHADE_CLOTH, 0.45, SHADE_RAG);
            if (pose.atLeast(RankLook.VETERAN)) {
                on.bend(new double[] {-0.02, -0.66 * thin, 0.62 - low, 0.24 * thin}, new double[] {0.12, 0, 0.6 - low, 0.44 * thin},
                        new double[] {-0.02, 0.66 * thin, 0.62 - low, 0.24 * thin}, SHADE_RAG, 0, SHADE_RAG);
            }
            if (pose.atLeast(RankLook.ELITE)) {
                for (int side = -1; side <= 1; side += 2) {
                    on.bend(new double[] {0.1, side * 0.5 * thin, 0.72 - low, 0.22 * thin}, new double[] {0.42, side * 0.8 * thin, 0.62 - low, 0.2 * thin},
                            new double[] {0.66, side * 0.82 * thin, 0.24 + 0.06 * side * sway - low, 0.24 * thin}, SHADE_CLOTH,
                            pose.atLeast(RankLook.CHAMPION) ? 0.13 : 0, GOLD);
                }
            }
            AffixLooks.onBack(on, pose, new double[] {-0.74, 0, 0.86 - low}, 0.7, 0.34, 0.42);
            on.head(0.08, 0, 1.16 - low, 0.72 * thin, SHADE_CLOTH,
                    Face.hooded(SHADE_DARK, 0.86, Face.Eyes.glowing(0.155, 0.36, 0.44, LAMP)));
            on.bend(new double[] {-0.3, 0, 1.46 - low, 0.44 * thin}, new double[] {-0.52, 0.03 * sway, 1.94 - low, 0.25 * thin},
                    new double[] {-0.86, 0.12 * sway, 2.16 - low, 0.04}, SHADE_CLOTH, 0, SHADE_CLOTH);
            AffixLooks.onHead(on, pose, 0.08, 0, 1.2 - low, 0.62 * thin);
        });
        return b.shadow(0.34 * thin).done();
    }
}
