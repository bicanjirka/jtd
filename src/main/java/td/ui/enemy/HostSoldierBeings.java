package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.Map;

/**
 * The host's soldiers, who walk every level: small figures in hoods and helms too big for them, each with the host's
 * one face, two warm eyes glowing in the dark of a hood or a visor. Rank adds to the figure from Veteran on. Its
 * members: {@link EnemyLook#CIRCLE}, {@link EnemyLook#SQUARE}, {@link EnemyLook#MENDER}, {@link EnemyLook#TRIANGLE},
 * {@link EnemyLook#JUGGERNAUT}, {@link EnemyLook#COURIER}, {@link EnemyLook#SKIRMISHER}, {@link EnemyLook#TEMPLAR},
 * {@link EnemyLook#RELAY}.
 */
final class HostSoldierBeings {

    /** The host's eyes, the same on every soldier. */
    private static final Color HOST_EYES = new Color(255, 244, 212);
    private static final Color STEEL = new Color(244, 232, 234);
    private static final Color GOLD = new Color(240, 200, 90);

    private HostSoldierBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.CIRCLE, new WalkingDesign(HostSoldierBeings::walker, Gait.of(1.5, 0.2)),
                EnemyLook.SQUARE, new WalkingDesign(HostSoldierBeings::knight, Gait.of(2.4, 0).fine()),
                EnemyLook.MENDER, new WalkingDesign(HostSoldierBeings::mender, Gait.of(2.4, 0).fine()),
                EnemyLook.TRIANGLE, new WalkingDesign(HostSoldierBeings::runner, Gait.of(2.4, 0).fine()),
                EnemyLook.JUGGERNAUT, new WalkingDesign(HostSoldierBeings::juggernaut, Gait.of(2.4, 0)),
                EnemyLook.COURIER, new WalkingDesign(HostSoldierBeings::courier, Gait.of(2.4, 0).fine()),
                EnemyLook.SKIRMISHER, new WalkingDesign(HostSoldierBeings::skirmisher, Gait.of(2.4, 0).fine()),
                EnemyLook.TEMPLAR, new WalkingDesign(HostSoldierBeings::templar, Gait.of(2.4, 0).fine()),
                EnemyLook.RELAY, new WalkingDesign(HostSoldierBeings::relay, Gait.of(2.4, 0).fine()));
    }

    /** The host's trim: steel, gold on a Champion. */
    private static Color trim(BeingPose pose) {
        return pose.atLeast(RankLook.CHAMPION) ? GOLD : STEEL;
    }

    /** A plate's upright half-axis, {@code half} long, leaning {@code lean} radians back from upright. */
    private static double[] leaning(double half, double lean) {
        return new double[] {-half * Math.sin(lean), 0, half * Math.cos(lean)};
    }

    private static double[] across(double half) {
        return new double[] {0, half, 0};
    }

    /** The host's face: its eyes in a dark patch of {@code patchSize} of the head. */
    private static Face hostFace(Color patch, double patchSize, double eyeSize, double spread, double lift) {
        return Face.hooded(patch, patchSize, Face.Eyes.glowing(eyeSize, spread, lift, HOST_EYES));
    }

    /**
     * A small pilgrim in a round cyan hood far too big for it: two bright eyes in the dark of the hood, a pack, quick feet.
     * Its rank grows its cowl: a pale mantle over its shoulders, then a broader one and narrowed eyes, then the hood's peak
     * bends up, gold at its tip on a Champion.
     */
    static Being walker(BeingPose pose) {
        double step = pose.step();
        double bob = 0.06 * Math.abs(step);
        double sway = 0.05 * step;
        Color hood = new Color(72, 200, 212);
        Color cloak = new Color(48, 156, 178);
        Color mantle = new Color(176, 236, 236);
        Color pack = new Color(206, 158, 100);
        Color boot = new Color(150, 106, 72);
        Color dark = new Color(22, 50, 62);
        double shoulders = pose.ranked(0, 0.36, 0.5, 0.5, 0.5);
        double thick = pose.ranked(0, 0.42, 0.45, 0.45, 0.45);
        double hz = 1.52 + bob;
        BeingSketch b = BeingSketch.smooth();
        for (int side = -1; side <= 1; side += 2) {
            BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
            b.ball(0.03 + foot.ahead(), side * 0.32, 0.19 + foot.up(), 0.21, boot);
        }
        // Far enough back to pass beside the body, never through it, as the being turns.
        b.ball(-0.85, 0, 0.84 + bob, 0.27, pack);
        b.seated(0, 0, 0.78, on -> {
            on.limb(0, 0, 0.6, 0.57, 0.02, sway, 1.08 + bob, 0.5, cloak);
            if (pose.atLeast(RankLook.SOLDIER)) {
                on.limb(0, sway - shoulders, 0.8 + bob, thick, 0, sway + shoulders, 0.8 + bob, thick, mantle);
            }
            AffixLooks.onShoulders(on, pose, new double[] {0, sway, 1.1 + bob}, 0.72, 0.24, 0.2);
            on.head(0.08, sway, hz, 0.62, hood, Face.hooded(dark, 0.76,
                    Face.Eyes.glowing(0.165, 0.44, 0.44, HOST_EYES).narrowed(pose.atLeast(RankLook.VETERAN))));
            peak(on, pose, sway, hz, hood);
            AffixLooks.onHead(on, pose, 0.06, sway, hz + 0.16, 0.5);
        });
        return b.shadow(0.72).sinking(pose.death());
    }

    /**
     * The Walker's peak: a soft tip hanging back, on the highest ranks bent up and curled over its brow. Never aside: then it
     * would stand up on one side of a lane and lie flat on the other. A Champion's curls on until its gold hangs before the
     * brow: then cloth, and never that gold, meets the badge over it.
     */
    private static void peak(BeingSketch b, BeingPose pose, double sway, double hz, Color hood) {
        if (!pose.atLeast(RankLook.ELITE)) {
            b.bend(new double[] {-0.26, sway, hz + 0.2, 0.33}, new double[] {-0.5, sway * 1.5, hz + 0.42, 0.21},
                    new double[] {-0.78, sway * 2, hz + 0.46, 0.07}, hood, 0, hood);
            return;
        }
        b.bend(new double[] {-0.2, sway, hz + 0.2, 0.42},
                new double[] {pose.ranked(0, 0, 0, -0.42, -0.16), sway * 1.5, pose.ranked(0, 0, 0, 2.6, 3.35), pose.ranked(0, 0, 0, 0.27, 0.2)},
                new double[] {pose.ranked(0, 0, 0, 0.02, 0.54), sway * 2, pose.ranked(0, 0, 0, 3.5, 2.95), 0.06}, hood,
                pose.atLeast(RankLook.CHAMPION) ? 0.15 : 0, GOLD);
    }

    /** A stout little knight peering over the square pink shield: a bucket helm, two eyes in its visor. */
    static Being knight(BeingPose pose) {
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
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.limb(-0.4, 0, 1.1 + bob, 0.36, -0.86, sway, 0.36, 0.52, crest);
        }
        b.limb(-0.05, 0, 0.4, 0.52, -0.05, sway, 0.92 + bob, 0.44, cloth);
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.08, 0.52, 1.06 + bob, 0.25, STEEL).ball(-0.08, -0.52, 1.06 + bob, 0.25, STEEL);
        }
        b.limb(0, sway, 1.3 + bob, 0.5, 0, sway, 1.62 + bob, 0.46, plate)
                .head(0, sway, 1.46 + bob, 0.5, plate, hostFace(visor, 0.56, 0.13, 0.45, 0.3));
        if (pose.atLeast(RankLook.ELITE)) {
            double plume = pose.atLeast(RankLook.CHAMPION) ? 1.3 : 1;
            b.limb(-0.02, sway, 2.14 + bob, 0.17 * plume, -0.5 * plume, sway * 2, 2.3 + bob * 2 + 0.1 * plume, 0.07, crest);
        }
        double lean = Math.toRadians(16);
        double half = 0.66;
        double[] across = {0, half, 0};
        double[] up = {-half * Math.sin(lean), 0, half * Math.cos(lean)};
        double sx = 0.66;
        double sz = 0.7 + bob * 0.5;
        if (pose.atLeast(RankLook.VETERAN)) {
            Color rim = pose.atLeast(RankLook.CHAMPION) ? GOLD : STEEL;
            b.plate(sx - 0.02, 0, sz, new double[] {0, half * 1.14, 0}, new double[] {up[0] * 1.14, 0, up[2] * 1.14}, 0.5, rim, back);
        }
        b.plate(sx, 0, sz, across, up, 0.5, plate, back)
                .plate(sx + 0.03, 0, sz + 0.01, new double[] {0, half * 0.55, 0}, new double[] {up[0] * 0.55, 0, up[2] * 0.55}, 0.55,
                        inset, back)
                .shadow(0.85);
        return b.sinking(pose.death());
    }

    /** A little healer in a green hood with a leaf's tip, carrying its green cross as a lantern that flares as it casts. */
    static Being mender(BeingPose pose) {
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
            b.limb(-0.02, -0.32, 1.1 + bob, 0.11, -0.02, 0.32, 1.1 + bob, 0.11, pose.atLeast(RankLook.CHAMPION) ? GOLD : STEEL);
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
        b.uprightBeam(px - arm, py, top, px + arm, py, top, 0.1, lamp)
                .beam(px, py, top - arm / BeingPainter.LIFT, px, py, top + arm / BeingPainter.LIFT, 0.1, lamp)
                .halo(px, py, top, 0.7 + 1.0 * cast, robe, 0.45 + 0.3 * cast)
                .shadow(0.76);
        return b.sinking(pose.death());
    }

    /** A scout running flat out, bent forward under a pointed yellow hood whose long tip streams out behind it. */
    static Being runner(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double turn = 2 * Math.PI * pose.gait();
        double bob = 0.08 * Math.abs(step);
        double sway = 0.04 * step;
        Color hood = new Color(226, 212, 80);
        Color tunic = new Color(176, 158, 52);
        Color boot = new Color(96, 80, 30);
        Color dark = new Color(62, 52, 18);
        BeingSketch b = new BeingSketch()
                .ball(0.2 + 0.46 * step, 0.24, 0.14 + 0.12 * Math.max(0, step), 0.16, boot)
                .ball(0.2 - 0.46 * step, -0.24, 0.14 + 0.12 * Math.max(0, -step), 0.16, boot)
                .limb(-0.06, 0, 0.42, 0.4, 0.26, sway, 0.96 + bob, 0.38, tunic);
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(0.12, 0.4, 1.08 + bob, 0.18, STEEL).ball(0.12, -0.4, 1.08 + bob, 0.18, STEEL);
        }
        double hz = 1.34 + bob;
        double midY = sway + 0.08 * Math.sin(turn - 0.8);
        double midZ = hz + 0.3 + 0.04 * Math.cos(turn - 0.8);
        double tipY = sway + 0.18 * Math.sin(turn - 1.6);
        double tipZ = hz + 0.16 + 0.1 * Math.cos(turn - 1.6);
        b.limb(0.2, sway, hz + 0.26, 0.3, -0.42, midY, midZ, 0.15, hood)
                .limb(-0.42, midY, midZ, 0.15, -1.1, tipY, tipZ, 0.04, hood)
                .head(0.42, sway, hz, 0.52, hood, hostFace(dark, 0.58, 0.14, 0.48, 0.3));
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(-1.12, tipY, tipZ, pose.atLeast(RankLook.CHAMPION) ? 0.14 : 0.11, trim(pose));
        }
        if (cast > 0) {
            b.lamp(-0.3, 0.5, 0.66 + bob, 0.06 + 0.12 * cast, new Color(255, 246, 170))
                    .halo(-0.3, 0.5, 0.66 + bob, 0.3 + 0.9 * cast, hood, 0.3 + 0.35 * cast);
        }
        return b.shadow(0.8).sinking(pose.death());
    }

    /** The host's heavy: a square-shouldered slab of a soldier under a great flat-topped helm, a plate on its chest, tiny feet. */
    private static Being juggernaut(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double rock = 0.06 * step;
        double bob = 0.03 * Math.abs(step);
        Color slate = new Color(120, 135, 160);
        Color deep = new Color(85, 95, 115);
        Color pale = new Color(158, 172, 194);
        Color boot = new Color(58, 64, 80);
        Color visor = new Color(26, 30, 42);
        BeingSketch b = new BeingSketch()
                .ball(0.1 + 0.14 * step, 0.36, 0.12, 0.16, boot)
                .ball(0.1 - 0.14 * step, -0.36, 0.12, 0.16, boot)
                .limb(0, rock, 0.48, 0.66, 0, rock, 0.92 + bob, 0.74, deep);
        double shoulder = pose.atLeast(RankLook.ELITE) ? 0.42 : 0.36;
        Color lid = pose.atLeast(RankLook.CHAMPION) ? GOLD : pale;
        b.ball(-0.04, 0.66 + rock, 1.1 + bob, shoulder, slate).ball(-0.04, -0.66 + rock, 1.1 + bob, shoulder, slate)
                .limb(0, rock, 1.3 + bob, 0.48, 0, rock, 1.5 + bob, 0.48, slate)
                .head(0.02, rock, 1.6 + bob, 0.48, slate, hostFace(visor, 0.52, 0.12, 0.42, 0.14))
                .plate(0, rock, 2.06 + bob, new double[] {0.34, 0, 0}, across(0.34), 0.35, lid, deep);
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.04, 0.66 + rock, 1.4 + bob, 0.14, trim(pose)).ball(-0.04, -0.66 + rock, 1.4 + bob, 0.14, trim(pose));
        }
        double lean = Math.toRadians(40);
        double sz = 0.86 + bob;
        if (pose.atLeast(RankLook.VETERAN)) {
            b.plate(0.62, rock, sz - 0.01, across(0.58), leaning(0.44, lean), 0.4, trim(pose), deep);
        }
        b.plate(0.66, rock, sz, across(0.5), leaning(0.38, lean), 0.4, pale, deep);
        if (cast > 0) {
            b.halo(0.7, rock, sz + 0.1, 0.5 + 1.2 * cast, new Color(190, 210, 255), 0.25 + 0.4 * cast);
        }
        return b.shadow(0.95).sinking(pose.death());
    }

    /** A tiny messenger at a sprint in a small lime cap, its satchel bouncing at its hip. */
    private static Being courier(BeingPose pose) {
        double step = pose.step();
        double bob = 0.1 * Math.abs(step);
        double sway = 0.04 * step;
        Color coat = new Color(208, 236, 120);
        Color cloth = new Color(160, 198, 90);
        Color boot = new Color(84, 108, 34);
        Color dark = new Color(44, 60, 18);
        Color leather = new Color(176, 124, 76);
        BeingSketch b = new BeingSketch()
                .ball(0.14 + 0.44 * step, 0.18, 0.12 + 0.12 * Math.max(0, step), 0.13, boot)
                .ball(0.14 - 0.44 * step, -0.18, 0.12 + 0.12 * Math.max(0, -step), 0.13, boot)
                .limb(0, 0, 0.38, 0.3, 0.16, sway, 0.82 + bob, 0.3, cloth);
        double bounce = 0.14 * (1 - Math.abs(step));
        b.ball(-0.2, 0.4, 0.56 + bounce, 0.27, leather);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(-0.06, 0.54, 0.62 + bounce, 0.09, trim(pose));
        }
        double capY = sway * 2;
        b.head(0.26, sway, 1.22 + bob, 0.5, coat, hostFace(dark, 0.6, 0.14, 0.5, 0.36))
                .limb(0.06, sway, 1.62 + bob, 0.22, -0.4, capY, 1.74 + bob, 0.04, cloth);
        if (pose.atLeast(RankLook.ELITE)) {
            b.limb(0.02, sway + 0.22, 1.66 + bob, 0.07, -0.42, capY + 0.3, 1.96 + bob, 0.03, STEEL);
        }
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.ball(-0.42, capY, 1.74 + bob, 0.09, GOLD);
        }
        return b.shadow(0.66).sinking(pose.death());
    }

    /** A light fencer on its toes, hopping from side to side behind a pale diamond buckler. */
    static Being skirmisher(BeingPose pose) {
        double step = pose.step();
        double hop = 0.14 * Math.abs(Math.cos(2 * Math.PI * pose.gait()));
        double side = 0.18 * step;
        Color teal = new Color(80, 220, 200);
        Color tunic = new Color(46, 160, 150);
        Color pale = new Color(186, 248, 236);
        Color boot = new Color(28, 86, 84);
        Color dark = new Color(16, 52, 52);
        BeingSketch b = new BeingSketch()
                .ball(0.1 + 0.2 * step, 0.18 + side, 0.12 + hop, 0.13, boot)
                .ball(0.1 - 0.2 * step, -0.18 + side, 0.12 + hop, 0.13, boot)
                .limb(0, side, 0.44 + hop, 0.28, 0.04, side, 1.0 + hop, 0.3, tunic);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.limb(0.04, -0.28 + side, 0.9 + hop, 0.09, 0.04, 0.28 + side, 0.9 + hop, 0.09, trim(pose));
        }
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.limb(-0.3, side, 1.1 + hop, 0.24, -0.6, side * 2, 0.36, 0.34, tunic);
        }
        b.head(0.08, side, 1.42 + hop, 0.5, teal, hostFace(dark, 0.58, 0.13, 0.5, 0.36))
                .limb(-0.18, side, 1.8 + hop, 0.18, -0.44, side * 1.6, 1.96 + hop, 0.05, teal);
        if (pose.atLeast(RankLook.ELITE)) {
            b.limb(0, side, 1.96 + hop, 0.08, -0.36, side * 2, 2.32 + hop, 0.06, STEEL);
        }
        double turn = Math.toRadians(60);
        double tilt = Math.toRadians(48);
        double c = Math.cos(turn);
        double s = Math.sin(turn);
        double wide = 0.34;
        double tall = 0.56;
        double[] along = {-s * wide, c * wide, 0};
        double[] up = {-c * Math.sin(tilt) * tall, -s * Math.sin(tilt) * tall, Math.cos(tilt) * tall};
        double bx = 0.34;
        double by = 0.56 + side;
        double bz = 0.96 + hop;
        if (pose.atLeast(RankLook.VETERAN)) {
            double k = 1.2;
            b.plate(bx - 0.03 * c, by - 0.03 * s, bz - 0.02, scaled(along, k), scaled(up, k), 2, trim(pose), dark);
        }
        b.plate(bx, by, bz, along, up, 2, pale, tunic);
        return b.shadow(0.66).sinking(pose.death());
    }

    /**
     * A paladin in ivory under a tall great helm, two eyes glowing in the dark of its visor slit, its pointed heater shield
     * bearing a violet diamond.
     */
    static Being templar(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double bob = 0.05 * Math.abs(step);
        double sway = 0.09 * step;
        Color ivory = new Color(236, 230, 214);
        Color cloth = new Color(206, 196, 172);
        Color back = new Color(170, 160, 140);
        Color boot = new Color(110, 98, 84);
        Color visor = new Color(48, 38, 62);
        Color violet = new Color(125, 85, 205);
        BeingSketch b = new BeingSketch()
                .ball(0.14 + 0.26 * step, 0.28, 0.15, 0.18, boot)
                .ball(0.14 - 0.26 * step, -0.28, 0.15, 0.18, boot);
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.limb(-0.4, sway, 1.1 + bob, 0.3, -0.8, sway * 2, 0.34, 0.44, violet);
        }
        b.limb(-0.04, 0, 0.42, 0.5, -0.04, sway, 0.96 + bob, 0.44, cloth);
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.06, 0.48 + sway, 1.08 + bob, 0.22, ivory).ball(-0.06, -0.48 + sway, 1.08 + bob, 0.22, ivory);
        }
        b.limb(-0.02, sway * 1.4, 1.26 + bob, 0.48, -0.02, sway * 1.6, 1.86 + bob, 0.48, ivory)
                .head(0.01, sway * 1.5, 1.6 + bob, 0.48, ivory,
                        Face.slit(visor, 0.5, Face.Eyes.glowing(0.085, 0.42, 0.62, HOST_EYES)));
        if (pose.atLeast(RankLook.ELITE)) {
            double plume = pose.atLeast(RankLook.CHAMPION) ? 1.3 : 1;
            b.limb(-0.04, sway * 1.8, 2.3 + bob, 0.15 * plume, -0.46 * plume, sway * 2.4, 2.5 + bob + 0.1 * plume, 0.06, violet);
        }
        double lean = Math.toRadians(50);
        double nx = Math.cos(lean);
        double nz = Math.sin(lean);
        double sx = 0.7;
        double sy = sway;
        double sz = 0.92 + bob;
        double width = 0.54;
        double[] lower = leaning(0.2, lean);
        double px = sx - lower[0];
        double pz = sz - lower[2];
        if (pose.atLeast(RankLook.VETERAN)) {
            double k = 1.14;
            b.plate(px - 0.03 * nx, sy, pz - 0.03 * nz, across(width * k), leaning(0.54 * k, lean), 2, trim(pose), back)
                    .plate(sx - 0.03 * nx, sy, sz - 0.03 * nz, across(width * k), leaning(0.34 * k, lean), 0.4, trim(pose), back);
        }
        b.plate(px, sy, pz, across(width), leaning(0.54, lean), 2, ivory, back)
                .plate(sx, sy, sz, across(width), leaning(0.34, lean), 0.4, ivory, back);
        Color gem = BeingPainter.mix(violet, new Color(226, 206, 255), cast);
        double gx = sx + 0.1 * nx;
        double gz = sz + 0.1 * nz;
        b.plate(gx, sy, gz, across(0.18), leaning(0.28, lean), 2, gem, back);
        if (cast > 0) {
            b.halo(gx, sy, gz, 0.4 + 1.0 * cast, violet, 0.25 + 0.4 * cast);
        }
        return b.shadow(0.86).sinking(pose.death());
    }

    /**
     * A signaller with a mast on its back: a pale lamp at the top, four short arms turning round it as it walks, flaring
     * as it calls for help.
     */
    static Being relay(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double gone = pose.death();
        double bob = 0.06 * Math.abs(step);
        double sway = 0.04 * step;
        Color coat = new Color(40, 185, 170);
        Color cloth = new Color(30, 148, 138);
        Color boot = new Color(22, 80, 76);
        Color dark = new Color(14, 52, 50);
        Color mast = new Color(70, 86, 92);
        Color core = BeingPainter.mix(new Color(215, 250, 245), dark, gone);
        BeingSketch b = new BeingSketch()
                .ball(0.3 + 0.24 * step, 0.28, 0.15, 0.18, boot)
                .ball(0.3 - 0.24 * step, -0.28, 0.15, 0.18, boot)
                .limb(0, 0, 0.42, 0.62, 0.02, sway, 1.06 + bob, 0.44, cloth)
                .ball(-0.56, 0, 0.86 + bob, 0.3, mast);
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.04, 0.44, 1.06 + bob, 0.2, STEEL).ball(-0.04, -0.44, 1.06 + bob, 0.2, STEEL);
        }
        b.head(0.08, sway, 1.52 + bob, 0.54, coat, hostFace(dark, 0.6, 0.14, 0.5, 0.42));
        double mx = -0.6;
        double top = 2.7 + bob + 0.2 * cast;
        b.limb(mx, 0, 0.9 + bob, 0.06, mx, sway, top, 0.05, mast);
        double spin = Math.PI / 2 * pose.gait();
        double reach = 0.4 + 0.12 * cast;
        Color arms = pose.atLeast(RankLook.VETERAN) ? STEEL : coat;
        for (int i = 0; i < 4; i++) {
            double a = spin + Math.PI / 2 * i;
            b.limb(mx + 0.12 * Math.cos(a), sway + 0.12 * Math.sin(a), top, 0.06, mx + reach * Math.cos(a), sway + reach * Math.sin(a),
                    top + 0.06, 0.05, arms);
            if (pose.atLeast(RankLook.CHAMPION)) {
                b.ball(mx + reach * Math.cos(a), sway + reach * Math.sin(a), top + 0.06, 0.08, GOLD);
            }
        }
        b.lamp(mx, sway, top, 0.18 + 0.08 * cast, core)
                .halo(mx, sway, top, 0.6 + 1.2 * cast, coat, (0.4 + 0.35 * cast) * (1 - gone))
                .shadow(0.8);
        return b.sinking(gone);
    }

    private static double[] scaled(double[] axis, double by) {
        return new double[] {axis[0] * by, axis[1] * by, axis[2] * by};
    }
}
