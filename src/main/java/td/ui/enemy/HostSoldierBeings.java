package td.ui.enemy;

import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * The host's soldiers, who walk every level: small figures in hoods and helms too big for them, each with the host's
 * one face, two warm eyes glowing in the dark of a hood or a visor. Rank adds to the figure from Veteran on. Its
 * members: {@link EnemyLook#CIRCLE}, {@link EnemyLook#SQUARE}, {@link EnemyLook#MENDER}, {@link EnemyLook#TRIANGLE},
 * {@link EnemyLook#JUGGERNAUT}, {@link EnemyLook#COURIER}, {@link EnemyLook#SKIRMISHER}, {@link EnemyLook#TEMPLAR},
 * {@link EnemyLook#RELAY}. Until a look's being is here, it keeps its outline.
 */
final class HostSoldierBeings {

    /** The host's eyes, the same on every soldier. */
    private static final Color HOST_EYES = new Color(255, 244, 212);
    private static final Color STEEL = new Color(244, 232, 234);
    private static final Color GOLD = new Color(240, 200, 90);

    private HostSoldierBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(
                EnemyLook.CIRCLE, HostSoldierBeings::walker,
                EnemyLook.SQUARE, HostSoldierBeings::knight,
                EnemyLook.MENDER, HostSoldierBeings::mender);
    }

    /** The host's face: its eyes in a dark patch of {@code patchSize} of the head. */
    private static Face hostFace(Color patch, double patchSize, double eyeSize, double spread, double lift) {
        return Face.hooded(patch, patchSize, Face.Eyes.glowing(eyeSize, spread, lift, HOST_EYES));
    }

    /** A small pilgrim in a round cyan hood far too big for it: two bright eyes in the dark of the hood, a pack, quick feet. */
    private static Being walker(BeingPose pose) {
        double step = pose.step();
        double bob = 0.07 * Math.abs(step);
        double sway = 0.05 * step;
        Color hood = new Color(72, 200, 212);
        Color cloak = new Color(52, 164, 184);
        Color pack = new Color(196, 150, 96);
        Color boot = new Color(40, 78, 96);
        Color dark = new Color(22, 50, 62);
        BeingSketch b = new BeingSketch()
                .ball(0.36 + 0.3 * step, 0.3, 0.16, 0.2, boot)
                .ball(0.36 - 0.3 * step, -0.3, 0.16, 0.2, boot)
                .limb(0, 0, 0.42, 0.66, 0.02, sway, 1.08 + bob, 0.42, cloak)
                .ball(-0.58, 0, 0.82 + bob, 0.3, pack);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.limb(-0.02, -0.34, 1.12 + bob, 0.12, -0.02, 0.34, 1.12 + bob, 0.12, pose.atLeast(RankLook.BOSS) ? GOLD : STEEL);
        }
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.04, 0.42, 1.06 + bob, 0.2, STEEL).ball(-0.04, -0.42, 1.06 + bob, 0.2, STEEL);
        }
        b.limb(-0.2, sway, 1.94 + bob, 0.22, -0.62, sway * 2, 2.04 + bob * 2, 0.07, hood)
                .head(0.08, sway, 1.52 + bob, 0.56, hood, hostFace(dark, 0.6, 0.14, 0.5, 0.42))
                .shadow(0.78);
        return b.sinking(pose.death());
    }

    /** A stout little knight peering over the square pink shield: a bucket helm, two eyes in its visor. */
    private static Being knight(BeingPose pose) {
        double step = pose.step();
        double bob = 0.06 * Math.abs(step);
        double sway = 0.04 * step;
        Color plate = new Color(232, 165, 170);
        Color inset = new Color(250, 208, 208);
        Color cloth = new Color(176, 108, 120);
        Color back = new Color(150, 92, 104);
        Color boot = new Color(96, 58, 70);
        Color visor = new Color(58, 34, 46);
        Color crest = new Color(206, 70, 86);
        BeingSketch b = new BeingSketch()
                .ball(0.16 + 0.28 * step, 0.3, 0.16, 0.2, boot)
                .ball(0.16 - 0.28 * step, -0.3, 0.16, 0.2, boot);
        if (pose.atLeast(RankLook.BOSS)) {
            b.limb(-0.4, 0, 1.1 + bob, 0.36, -0.86, sway, 0.36, 0.52, crest);
        }
        b.limb(-0.05, 0, 0.4, 0.52, -0.05, sway, 0.92 + bob, 0.44, cloth);
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.08, 0.52, 1.06 + bob, 0.25, STEEL).ball(-0.08, -0.52, 1.06 + bob, 0.25, STEEL);
        }
        b.limb(0, sway, 1.3 + bob, 0.5, 0, sway, 1.62 + bob, 0.46, plate)
                .head(0, sway, 1.46 + bob, 0.5, plate, hostFace(visor, 0.56, 0.13, 0.45, 0.3));
        if (pose.atLeast(RankLook.ELITE)) {
            double plume = pose.atLeast(RankLook.BOSS) ? 1.3 : 1;
            b.limb(-0.02, sway, 2.14 + bob, 0.17 * plume, -0.5 * plume, sway * 2, 2.3 + bob * 2 + 0.1 * plume, 0.07, crest);
        }
        double lean = Math.toRadians(16);
        double half = 0.66;
        double[] across = {0, half, 0};
        double[] up = {-half * Math.sin(lean), 0, half * Math.cos(lean)};
        double sx = 0.66;
        double sz = 0.7 + bob * 0.5;
        if (pose.atLeast(RankLook.VETERAN)) {
            Color rim = pose.atLeast(RankLook.BOSS) ? GOLD : STEEL;
            b.plate(sx - 0.02, 0, sz, new double[] {0, half * 1.14, 0}, new double[] {up[0] * 1.14, 0, up[2] * 1.14}, 0.5, rim, back);
        }
        b.plate(sx, 0, sz, across, up, 0.5, plate, back)
                .plate(sx + 0.03, 0, sz + 0.01, new double[] {0, half * 0.55, 0}, new double[] {up[0] * 0.55, 0, up[2] * 0.55}, 0.55,
                        inset, back)
                .shadow(0.85);
        return b.sinking(pose.death());
    }

    /** A little healer in a green hood with a leaf's tip, carrying its green cross as a lantern that flares as it casts. */
    private static Being mender(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double bob = 0.06 * Math.abs(step) + 0.12 * cast;
        double sway = 0.04 * step;
        Color robe = new Color(96, 196, 130);
        Color hood = new Color(120, 220, 150);
        Color dark = new Color(26, 62, 46);
        Color wood = new Color(134, 100, 70);
        Color lamp = new Color(240, 255, 244);
        BeingSketch b = new BeingSketch()
                .ball(0.3 + 0.24 * step, 0.26, 0.14, 0.17, dark)
                .ball(0.3 - 0.24 * step, -0.26, 0.14, 0.17, dark)
                .limb(0, 0, 0.42, 0.62, 0.02, sway, 1.08 + bob, 0.4, robe);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.limb(-0.02, -0.32, 1.1 + bob, 0.11, -0.02, 0.32, 1.1 + bob, 0.11, pose.atLeast(RankLook.BOSS) ? GOLD : STEEL);
        }
        b.limb(-0.16, sway, 1.9 + bob, 0.2, -0.5, sway * 2, 2.14 + bob, 0.05, hood)
                .head(0.06, sway, 1.5 + bob, 0.52, hood, hostFace(dark, 0.58, 0.13, 0.5, 0.42));
        double px = 0.5;
        double py = 0.6;
        b.limb(px, py, 0.06, 0.05, px, py, 2.3, 0.05, wood);
        double arm = 0.3 * (1 + 0.5 * cast);
        double top = 2.5 + 0.3 * cast;
        if (pose.atLeast(RankLook.ELITE)) {
            b.lamp(px, py, top - 0.42, 0.08, GOLD);
        }
        b.beam(px - arm, py, top, px + arm, py, top, 0.1, lamp)
                .beam(px, py - arm, top, px, py + arm, top, 0.1, lamp)
                .halo(px, py, top, 0.7 + 1.0 * cast, robe, 0.45 + 0.3 * cast)
                .shadow(0.76);
        return b.sinking(pose.death());
    }
}
