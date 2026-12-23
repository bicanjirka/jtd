package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The host's soldiers, who walk every level: small figures in hoods and helms too big for them, each with the host's
 * one face, two warm eyes glowing in the dark of a hood or a visor, and each told by what it carries. Rank grows each one's own
 * part: pale at the shoulders first, then what it carries, gold in one place on a Champion. Its
 * members: {@link EnemyLook#CIRCLE}, {@link EnemyLook#SQUARE}, {@link EnemyLook#MENDER}, {@link EnemyLook#TRIANGLE},
 * {@link EnemyLook#JUGGERNAUT}, {@link EnemyLook#COURIER}, {@link EnemyLook#SKIRMISHER}, {@link EnemyLook#TEMPLAR},
 * {@link EnemyLook#RELAY}.
 */
final class HostSoldierBeings {

    /** The host's eyes, the same on every soldier. */
    private static final Color HOST_EYES = new Color(255, 244, 212);
    private static final Color GOLD = new Color(240, 200, 90);

    private HostSoldierBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.CIRCLE, new WalkingDesign(HostSoldierBeings::walker, Gait.of(1.5, 0.2)),
                EnemyLook.SQUARE, new WalkingDesign(HostSoldierBeings::knight, Gait.of(1.4, 0.18).fine()),
                EnemyLook.MENDER, new WalkingDesign(HostSoldierBeings::mender, Gait.of(1.4, 0.16).fine()),
                EnemyLook.TRIANGLE, new WalkingDesign(HostSoldierBeings::runner, Gait.of(2.3, 0.34).fine()),
                EnemyLook.JUGGERNAUT, new WalkingDesign(HostSoldierBeings::juggernaut, Gait.of(1.3, 0.18).fine()),
                EnemyLook.COURIER, new WalkingDesign(HostSoldierBeings::courier, Gait.of(2, 0.3).fine()),
                EnemyLook.SKIRMISHER, new WalkingDesign(HostSoldierBeings::skirmisher, Gait.of(2, 0.3).fine()),
                EnemyLook.TEMPLAR, new WalkingDesign(HostSoldierBeings::templar, Gait.of(1.4, 0.18).fine()),
                EnemyLook.RELAY, new WalkingDesign(HostSoldierBeings::relay, Gait.of(1.4, 0.16).fine()));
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

    /** A stout little knight peering over its square shield: a flat-topped bucket helm, two eyes in its dark slit. */
    static Being knight(BeingPose pose) {
        double step = pose.step();
        double bob = 0.05 * Math.abs(step);
        double sway = 0.04 * step;
        Color plate = new Color(234, 158, 168);
        Color cloth = new Color(172, 94, 114);
        Color pale = new Color(255, 218, 216);
        Color boot = new Color(104, 60, 76);
        Color visor = new Color(54, 28, 42);
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.78, on -> {
            feet(on, pose, -0.04, 0.32, 0.22, boot);
            on.limb(-0.05, 0, 0.5, 0.55, -0.04, sway, 1.0 + bob, 0.5, cloth);
            double pauldron = pose.ranked(0, 0.29, 0.38, 0.38, 0.38);
            for (int side = -1; side <= 1 && pauldron > 0; side += 2) {
                double y = side * (0.42 + pauldron * 0.7) + sway;
                on.cut(new double[] {-0.08, y, 0.6 + bob}, new double[] {-0.08, y, 0.78 + bob}, new double[] {pauldron + 0.08, pauldron + 0.06}, new double[] {0.38, 0.36}, 8, cloth)
                        .cut(new double[] {-0.08, y, 0.78 + bob}, new double[] {-0.08, y - side * 0.04, 0.88 + bob}, new double[] {pauldron, pauldron - 0.05}, new double[] {0.28, 0.24}, 8, pale);
            }
            AffixLooks.onShoulders(on, pose, new double[] {-0.08, sway, 1.04 + bob}, 0.74, 0.26, 0.24);
            double hz = 1.56 + bob;
            on.cut(new double[] {-0.1, sway, hz - 0.3}, new double[] {-0.2, sway, hz + 0.4}, new double[] {0.54, 0.58}, new double[] {0.48, 0.48}, 8, plate)
                    .head(-0.04, sway, hz, 0.53, plate, slitFace(visor, 0.95, new double[] {0.155, 0.5, 0.36}, pose))
                    .cut(new double[] {-0.27, sway, hz + 0.22}, new double[] {-0.3, sway, hz + 0.46}, new double[] {0.56, 0.58}, new double[] {0.36, 0.37}, 8, cloth)
                    .cut(new double[] {-0.3, sway, hz + 0.46}, new double[] {-0.3, sway, hz + 0.56}, new double[] {0.53, 0.5}, new double[] {0.32, 0.29}, 8, plate);
            AffixLooks.onHead(on, pose, -0.16, sway, hz + 0.26, 0.64);
        });
        double wide = pose.ranked(0.62, 0.62, 0.68, 0.84, 0.96);
        double wing = pose.ranked(0.62, 0.62, 0.66, 0.82, 1.0);
        double[][] shape = {{wide, -0.55}, {wide, wing}, {wide * 0.62, 0.62}, {-wide * 0.62, 0.62}, {-wide, wing}, {-wide, -0.55}};
        double[][] boss = {{wide * 0.24, -0.3}, {wide * 0.24, 0.34}, {-wide * 0.24, 0.34}, {-wide * 0.24, -0.3}};
        shield(b, new double[] {0.86, 0, 0.62 + bob * 0.5}, new double[] {0, 0.42}, new double[][][] {shape, boss}, new Color[] {cloth, plate, pose.atLeast(RankLook.CHAMPION) ? GOLD : pale});
        return b.shadow(0.85).sinking(pose.death());
    }

    /** A little healer in a green hood with a leaf's tip, its green cross a lantern on the staff in its hand, flaring as it casts. */
    static Being mender(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double bob = 0.05 * Math.abs(step) + 0.12 * cast;
        double sway = 0.04 * step;
        Color robe = new Color(86, 186, 122);
        Color hood = new Color(120, 220, 150);
        Color pale = new Color(206, 250, 206);
        Color dark = new Color(26, 62, 46);
        Color wood = new Color(170, 126, 84);
        Color lamp = new Color(240, 255, 244);
        BeingSketch b = BeingSketch.smooth();
        double hx = 1.0;
        double hy = 0.72;
        b.seated(0, 0, 0.78, on -> {
            feet(on, pose, 0.04, 0.27, 0.2, new Color(120, 92, 64));
            on.limb(0, 0, 0.44, 0.62, 0.02, sway, 1.08 + bob, 0.42, robe);
            double leaf = pose.ranked(0, 0.7, 0.84, 0.84, 0.84);
            for (int side = -1; side <= 1 && leaf > 0; side += 2) {
                on.limb(-0.06, side * 0.3, 1.04 + bob, 0.26, -0.42, side * leaf, 0.8 + bob, 0.09, pale);
            }
            AffixLooks.onShoulders(on, pose, new double[] {-0.04, sway, 1.14 + bob}, 0.7, 0.28, 0.24);
            on.limb(0.02, 0.4, 1.0 + bob, 0.17, hx - 0.16, hy - 0.04, 0.97 + bob, 0.12, robe)
                    .limb(-0.2, sway, 1.86 + bob, 0.26, -0.62, sway * 2, 2.0 + bob, 0.05, hood)
                    .head(0.08, sway, 1.5 + bob, 0.55, hood, hoodFace(dark, 0.72, 0.15, pose));
            AffixLooks.onHead(on, pose, 0.06, sway, 1.64 + bob, 0.46);
        });
        double arm = pose.ranked(0.3, 0.3, 0.32, 0.36, 0.39) * (1 + 0.4 * cast);
        double top = pose.ranked(2.25, 2.25, 2.3, 2.45, 2.58) + 0.3 * cast;
        b.seated(hx, hy, 0.78, staff -> {
            staff.limb(hx, hy, 0.05, 0.06, hx, hy, top, 0.05, wood).ball(hx, hy, 0.98 + bob, 0.14, pale);
            if (pose.atLeast(RankLook.ELITE)) {
                staff.limb(hx, hy, top - 0.8, 0.09, hx + 0.12, hy + 0.4, top - 0.4, 0.03, hood)
                        .limb(hx, hy, top - 0.8, 0.09, hx - 0.12, hy - 0.4, top - 0.4, 0.03, hood);
            }
            staff.uprightBeam(hx - arm, hy, top, hx + arm, hy, top, 0.11, lamp)
                    .beam(hx, hy, top - arm / BeingPainter.LIFT, hx, hy, top + arm / BeingPainter.LIFT, 0.11, lamp);
            if (pose.atLeast(RankLook.CHAMPION)) {
                staff.lamp(hx, hy, top, 0.16, GOLD);
            }
        });
        return b.halo(hx, hy, top, 0.7 + 1.0 * cast, robe, 0.4 + 0.3 * cast).shadow(0.76).sinking(pose.death());
    }

    /** A scout running flat out, bent forward under a pointed yellow hood whose long tip streams out behind it. */
    static Being runner(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double turn = 2 * Math.PI * pose.gait();
        double bob = 0.08 * Math.abs(step);
        double sway = 0.04 * step;
        Color hood = new Color(236, 216, 76);
        Color tunic = new Color(188, 160, 48);
        Color pale = new Color(255, 246, 190);
        Color boot = new Color(132, 92, 40);
        Color dark = new Color(62, 48, 18);
        double hz = 1.34 + bob;
        double tipY = sway + 0.16 * Math.sin(turn - 1.6);
        double tipZ = hz + 0.16 + 0.1 * Math.cos(turn - 1.6);
        BeingSketch b = BeingSketch.smooth();
        b.seated(0.1, 0, 0.8, on -> {
            legs(on, pose, new double[] {-0.02, 0.2, 0.62 + bob}, 0.15, 0.19, tunic, boot);
            double scarf = pose.ranked(0, 0, 0.65, 1.05, 1.3);
            if (scarf > 0) {
                on.bend(new double[] {0.1, 0.26, 1.0 + bob, 0.2}, new double[] {-0.5 * scarf, 0.46 - tipY * 0.3, 0.94 + bob, 0.17},
                        new double[] {-scarf, 0.44 + tipY, 0.9 + bob, 0.1}, pale, 0, pale);
            }
            on.limb(-0.1, 0, 0.66 + bob, 0.38, 0.22, sway, 1.0 + bob, 0.38, tunic);
            double mantle = pose.ranked(0, 0.34, 0.42, 0.42, 0.42);
            if (mantle > 0) {
                on.limb(0.16, sway - mantle, 1.0 + bob, 0.24, 0.16, sway + mantle, 1.0 + bob, 0.24, pale);
            }
            AffixLooks.onShoulders(on, pose, new double[] {0.1, sway, 1.16 + bob}, 0.52, 0.24, 0.2);
            on.bend(new double[] {0.22, sway, hz + 0.24, 0.36}, new double[] {-0.42, sway + 0.08 * Math.sin(turn - 0.8), hz + 0.3, 0.2},
                            new double[] {pose.ranked(-1.1, -1.1, -1.1, -1.25, -1.4), tipY, tipZ, 0.05}, hood, pose.atLeast(RankLook.CHAMPION) ? 0.2 : 0, GOLD)
                    .head(0.42, sway, hz, 0.53, hood, hoodFace(dark, 0.72, 0.155, pose));
            AffixLooks.onHead(on, pose, 0.4, sway, hz + 0.14, 0.45);
        });
        if (cast > 0) {
            b.lamp(-0.3, 0.5, 0.66 + bob, 0.06 + 0.12 * cast, new Color(255, 246, 170))
                    .halo(-0.3, 0.5, 0.66 + bob, 0.3 + 0.9 * cast, hood, 0.3 + 0.35 * cast);
        }
        return b.shadow(0.8).sinking(pose.death());
    }

    /**
     * The host's heavy: a wide man in dark plate, a paler flat-topped helm sunk between its shoulders, fists held before it, on
     * the highest ranks a gorget seated on its shoulders behind its head.
     */
    private static Being juggernaut(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double rock = 0.05 * step;
        double bob = 0.04 * Math.abs(step);
        Color slate = new Color(70, 84, 114);
        Color deep = new Color(58, 69, 92);
        Color pale = new Color(148, 164, 190);
        Color rim = new Color(206, 216, 232);
        Color boot = new Color(50, 57, 76);
        Color visor = new Color(24, 28, 42);
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.85, on -> {
            feet(on, pose, 0.08, 0.38, 0.27, boot);
            on.cut(new double[] {-0.04, 0, 0.36}, new double[] {-0.04, rock, 1.26 + bob}, new double[] {0.54, 0.68}, new double[] {0.5, 0.54}, 8, deep);
            panel(on, new double[] {0.62, rock, 0.88 + bob}, new double[] {0, 0.5}, new double[][] {{0.36, -0.5}, {0.5, 0.3}, {-0.5, 0.3}, {-0.36, -0.5}}, pale);
            double tier = pose.ranked(0, 0.36, 0.42, 0.4, 0.4);
            double gorget = pose.ranked(0, 0, 0, 1.78, 1.96) + bob;
            for (int side = -1; side <= 1; side += 2) {
                double y = side * 0.64 + rock;
                double swing = 0.56 - 0.16 * step * side;
                on.limb(0, y, 1.0 + bob, 0.24, swing, y, 0.8 + bob, 0.2, deep).ball(swing + 0.14, y, 0.8 + bob, 0.27, slate);
                if (tier > 0) {
                    on.cut(new double[] {-0.1, y + side * 0.06, 0.82 + bob}, new double[] {-0.1, y + side * 0.03, 1.04 + bob}, new double[] {tier, tier - 0.04}, new double[] {tier + 0.14, tier + 0.08}, 8, pale);
                }
                on.cut(new double[] {-0.1, y, 0.98 + bob}, new double[] {-0.1, y - side * 0.08, 1.3 + bob}, new double[] {0.33, 0.21}, new double[] {0.46, 0.3}, 8, deep);
            }
            if (pose.atLeast(RankLook.ELITE)) {
                on.cut(new double[] {-0.3, rock, 1.1}, new double[] {-0.4, rock, gorget}, new double[] {0.5, 0.58}, new double[] {0.24, 0.17}, 8, slate);
                on.cut(new double[] {-0.4, rock, gorget}, new double[] {-0.41, rock, gorget + 0.1}, new double[] {0.6, 0.6}, new double[] {0.17, 0.14}, 8,
                        pose.atLeast(RankLook.CHAMPION) ? GOLD : rim);
            }
            AffixLooks.onShoulders(on, pose, new double[] {-0.1, rock, 1.32 + bob}, 0.66, 0.28, 0.25);
            double hz = 1.56 + bob;
            on.head(0.28, rock, hz, 0.46, slate, slitFace(visor, 0.6, new double[] {0.145, 0.46, 0.3}, pose))
                    .cut(0.14, rock, hz + 0.36, 0.42, 0.14, rock, hz + 0.56, 0.36, 8, pale);
            AffixLooks.onHead(on, pose, 0.26, rock, hz + 0.24, 0.42);
        });
        if (cast > 0) {
            b.halo(0.7, rock, 0.96 + bob, 0.5 + 1.2 * cast, new Color(190, 210, 255), 0.25 + 0.4 * cast);
        }
        return b.shadow(0.98).sinking(pose.death());
    }

    /** A tiny messenger at a sprint in a small round lime cap, a satchel as big as itself bouncing on its back. */
    private static Being courier(BeingPose pose) {
        double step = pose.step();
        double bob = 0.1 * Math.abs(step);
        double sway = 0.04 * step;
        Color coat = new Color(201, 235, 117);
        Color cloth = new Color(134, 178, 64);
        Color boot = new Color(92, 104, 40);
        Color dark = new Color(44, 58, 18);
        Color leather = new Color(186, 124, 72);
        Color flap = new Color(168, 94, 40);
        Color paper = new Color(255, 250, 226);
        Color pale = new Color(240, 252, 190);
        double bounce = 0.12 * (1 - Math.abs(step));
        double bag = pose.ranked(0.34, 0.34, 0.42, 0.42, 0.42);
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.7, on -> {
            legs(on, pose, new double[] {0, 0.17, 0.5 + bob}, 0.12, 0.16, cloth, boot);
            for (int i = 0; i < pose.ranked(0, 1, 2, 2, 2); i++) {
                on.limb(-0.52, 0.3 - 0.36 * i, 0.8 + bounce, 0.1, -0.72, 0.42 - 0.5 * i, 1.36 + bounce, 0.1, paper);
            }
            box(on, new double[] {-0.52, 0.16, 0.42 + bounce}, 0.36, bag, 0.24, leather);
            box(on, new double[] {-0.52, 0.16, 0.76 + bounce}, 0.2, bag + 0.05, 0.29, flap);
            on.lamp(-0.82, 0.16, 0.8 + bounce, 0.08, paper);
            on.limb(0, 0, 0.5 + bob, 0.3, 0.12, sway, 0.84 + bob, 0.32, cloth);
            double scarf = pose.ranked(0, 0.42, 0.52, 0.52, 0.52);
            if (scarf > 0) {
                on.limb(0.1, sway - scarf, 0.86 + bob, scarf * 0.45, 0.1, sway + scarf, 0.86 + bob, scarf * 0.45, pale);
            }
            AffixLooks.onShoulders(on, pose, new double[] {0.08, sway, 1.0 + bob}, 0.62, 0.26, 0.22);
            double hz = 1.2 + bob;
            on.head(0.24, sway, hz, 0.5, coat, hoodFace(dark, 0.72, 0.15, pose));
            if (pose.atLeast(RankLook.ELITE)) {
                feather(on, new double[] {-0.1, sway + 0.24, hz + 0.6}, pose.ranked(0, 0, 0, 0.6, 0.74), paper, pose.atLeast(RankLook.CHAMPION) ? GOLD : flap);
            }
            on.cut(0.08, sway, hz + 0.34, 0.33, 0.02, sway, hz + 0.66, 0.33, 10, coat);
            AffixLooks.onHead(on, pose, 0.24, sway, hz + 0.16, 0.42);
        });
        return b.shadow(0.66).sinking(pose.death());
    }

    /** A quill stuck in a cap at {@code foot}, {@code size} long and leaning back: a broad vane with a notch, bound at its foot in {@code ring}. */
    private static void feather(BeingSketch b, double[] foot, double size, Color vane, Color ring) {
        double[] turn = {-0.3, 0.95};
        double[][] shape = {{-0.04, 0}, {-0.2, 0.26}, {-0.27, 0.62}, {-0.14, 0.94}, {0.06, 1.08}, {0.2, 0.86}, {0.1, 0.7}, {0.25, 0.62}, {0.2, 0.28}, {0.04, 0}};
        double[][] shaft = {{-0.025, -0.1}, {-0.03, 0.9}, {0.03, 0.9}, {0.025, -0.1}};
        panel(b, foot, turn, scaled(shape, size), vane);
        panel(b, foot, turn, scaled(shaft, size), BeingPainter.mix(vane, ring, 0.5));
        b.lamp(foot[0], foot[1], foot[2], 0.1, ring);
    }

    /**
     * A slim fencer on its toes, its blade held out before it and a small kite buckler on its other arm; ribbons stream from its
     * mask, then a second blade lies across its back.
     */
    static Being skirmisher(BeingPose pose) {
        double step = pose.step();
        double hop = 0.12 * Math.abs(Math.cos(2 * Math.PI * pose.gait()));
        double side = 0.06 * step;
        Color teal = new Color(84, 226, 206);
        Color tunic = new Color(40, 150, 142);
        Color pale = new Color(204, 252, 242);
        Color boot = new Color(38, 104, 102);
        Color dark = new Color(16, 52, 52);
        Color ribbons = new Color(46, 162, 154);
        Color blade = new Color(238, 246, 255);
        Color steel = new Color(122, 150, 168);
        double hz = 1.42 + hop;
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.78, on -> {
            legs(on, pose, new double[] {0, 0.2, 0.6 + hop}, 0.12, 0.16, tunic, boot);
            double ribbon = pose.ranked(0, 0.55, 0.75, 0.75, 0.75);
            on.limb(0, 0, 0.6 + hop, 0.24, 0.04, side, 1.02 + hop, 0.28, tunic);
            for (int s = -1; s <= 1 && ribbon > 0; s += 2) {
                on.bend(new double[] {-0.3, side, hz + 0.1, 0.15}, new double[] {-0.3 - 0.44 * ribbon, -0.1 + s * 0.16 - side, hz - 0.1, 0.14},
                        new double[] {-0.3 - (0.88 + 0.12 * s) * ribbon, -0.24 + s * 0.2 - side * 3, hz - 0.5, 0.06}, ribbons, 0, ribbons);
            }
            on.limb(0.02, -0.22 + side, 1.0 + hop, 0.13, 0.34, -0.38 + side, 0.92 + hop, 0.1, tunic);
            double second = pose.ranked(0, 0, 0, 0.7, 0.9);
            if (second > 0) {
                on.flow(-0.3, 0, 1.2 + hop, 0.09, -0.3 - 0.8 * second, 0.7 * second, 1.5 + hop, 0.05, steel);
            }
            AffixLooks.onShoulders(on, pose, new double[] {0, side, 1.08 + hop}, 0.58, 0.26, 0.22);
            on.head(0.08, side, hz, 0.45, teal, hoodFace(dark, 0.7, 0.14, pose));
            AffixLooks.onHead(on, pose, 0.08, side, hz + 0.14, 0.38);
        });
        double reach = pose.ranked(1.25, 1.25, 1.3, 1.45, 1.6);
        double[] hand = {0.42, -0.42 + side, 0.9 + hop};
        b.seated(hand[0] + 0.2, hand[1], 0.78, arm -> {
            arm.flow(hand[0], hand[1], hand[2], 0.09, reach, -0.3 + side, 1.0 + hop, 0.05, blade)
                    .ball(hand[0] + 0.06, hand[1], hand[2], 0.14, pose.atLeast(RankLook.CHAMPION) ? GOLD : pale);
        });
        double[][] kite = {{0, -0.62}, {0.4, 0.1}, {0, 0.5}, {-0.4, 0.1}};
        shield(b, new double[] {0.34, 0.6 + side, 0.86 + hop}, new double[] {0.9, 0.7}, new double[][][] {kite, scaled(kite, 0.34)}, new Color[] {boot, pale, teal});
        return b.shadow(0.66).sinking(pose.death());
    }

    /**
     * A paladin in ivory under a tall great helm banded in violet, two eyes glowing in the dark of its slit, its heater shield
     * edged in violet and set with a violet gem; its shoulders grow into plates of the shield's shape.
     */
    static Being templar(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double bob = 0.05 * Math.abs(step);
        double sway = 0.05 * step;
        Color ivory = new Color(236, 228, 208);
        Color cloth = new Color(128, 104, 168);
        Color boot = new Color(110, 98, 84);
        Color visor = new Color(48, 34, 66);
        Color violet = new Color(125, 85, 205);
        double hz = 1.5 + bob;
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.78, on -> {
            feet(on, pose, 0.04, 0.3, 0.21, boot);
            on.limb(-0.04, 0, 0.46, 0.56, -0.04, sway, 1.02 + bob, 0.46, cloth);
            double shoulder = pose.ranked(0, 0.26, 0.34, 0.34, 0.34);
            if (shoulder > 0) {
                on.ball(-0.06, 0.54 + sway, 1.02 + bob, shoulder, ivory).ball(-0.06, -0.54 + sway, 1.02 + bob, shoulder, ivory);
            }
            if (pose.atLeast(RankLook.ELITE)) {
                double grown = pose.ranked(0, 0, 0, 0.85, 1.05);
                double[][] plate = scaled(new double[][] {{0.12, -0.4}, {0.36, -0.1}, {0.42, 0.5}, {-0.42, 0.5}, {-0.36, -0.1}, {-0.12, -0.4}}, grown);
                Color rim = pose.atLeast(RankLook.CHAMPION) ? GOLD : violet;
                for (int side = -1; side <= 1; side += 2) {
                    shield(on, new double[] {-0.1, side * 0.72 + sway, 1.16 + bob}, new double[] {side * 1.2, 0.8}, new double[][][] {plate, scaled(plate, 0.3)},
                            new Color[] {rim, ivory, ivory});
                }
            }
            AffixLooks.onShoulders(on, pose, new double[] {-0.04, sway, 1.2 + bob}, 0.68, 0.27, 0.23);
            on.head(0.03, sway, hz, 0.52, ivory, slitFace(visor, 0.52, new double[] {0.135, 0.58, 0.6}, pose))
                    .mark(visor, 0.13, new double[] {1, 0, 0.35}, 0.47, sway, hz + 0.28, 0.52, sway, hz)
                    .cut(-0.16, sway, hz + 0.3, 0.42, -0.17, sway, hz + 0.44, 0.42, 8, violet)
                    .cut(-0.18, sway, hz + 0.44, 0.38, -0.22, sway, hz + 0.82, 0.24, 8, ivory);
            AffixLooks.onHead(on, pose, 0.02, sway, hz + 0.24, 0.46);
        });
        Color gem = BeingPainter.mix(violet, new Color(226, 206, 255), cast);
        double[][] heater = {{0, -0.72}, {0.44, -0.16}, {0.56, 0.44}, {-0.56, 0.44}, {-0.44, -0.16}};
        double[] at = {0.86, sway, 0.7 + bob};
        shield(b, at, new double[] {0, 0.75}, new double[][][] {heater, {{0, -0.26}, {0.19, 0.06}, {0, 0.36}, {-0.19, 0.06}}}, new Color[] {violet, ivory, gem});
        if (cast > 0) {
            b.halo(at[0], at[1], at[2], 0.4 + 1.0 * cast, violet, 0.25 + 0.4 * cast);
        }
        return b.shadow(0.86).sinking(pose.death());
    }

    /**
     * A signaller in a headset, a mast behind its shoulder: a pale lamp at the top, four arms turning round it as it walks,
     * flaring as it calls. Behind its middle the mast would stand under the rank's badge in the facings seen most.
     */
    static Being relay(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double gone = pose.death();
        double bob = 0.05 * Math.abs(step);
        double sway = 0.04 * step;
        Color coat = new Color(40, 185, 170);
        Color cloth = new Color(30, 140, 132);
        Color boot = new Color(26, 92, 88);
        Color dark = new Color(14, 52, 50);
        Color mast = new Color(112, 138, 146);
        Color pale = new Color(206, 244, 236);
        Color core = BeingPainter.mix(new Color(255, 252, 214), dark, gone);
        double mx = -0.68;
        double my = -0.68;
        double top = 1.6 + bob + 0.2 * cast;
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.78, on -> {
            feet(on, pose, 0.04, 0.3, 0.21, boot);
            on.limb(0, 0, 0.48, 0.58, 0.02, sway, 1.06 + bob, 0.46, cloth);
            AffixLooks.onShoulders(on, pose, new double[] {0.06, sway, 1.08 + bob}, 0.7, 0.28, 0.24);
            // High on the hood: lower, the near one shows under the face as a grin.
            on.ball(0.02, 0.5 + sway, 1.9 + bob, 0.18, mast).ball(0.02, -0.5 + sway, 1.9 + bob, 0.18, mast)
                    .head(0.1, sway, 1.5 + bob, 0.54, coat, hoodFace(dark, 0.72, 0.15, pose));
            AffixLooks.onHead(on, pose, 0.08, sway, 1.64 + bob, 0.45);
        });
        b.seated(mx, my, 0.78, on -> {
            box(on, new double[] {mx, my, 0.4 + bob}, 0.5, 0.2, 0.2, mast);
            on.limb(mx, my, 0.8 + bob, 0.09, mx, my, top, 0.07, mast);
            double reach = pose.ranked(0.4, 0.4, 0.4, 0.44, 0.46) + 0.1 * cast;
            double paddle = pose.ranked(0.1, 0.14, 0.17, 0.19, 0.21);
            for (int i = 0; i < 4; i++) {
                double a = Math.PI * pose.gait() + Math.PI / 2 * i;
                double x = mx + reach * Math.cos(a);
                double y = my + reach * Math.sin(a);
                on.limb(mx, my, top, 0.07, x, y, top, 0.06, mast).ball(x, y, top, paddle, i % 2 == 0 ? pale : coat);
            }
            if (pose.atLeast(RankLook.CHAMPION)) {
                on.ball(mx, my, top, 0.27, GOLD);
            }
            on.lamp(mx, my, top, 0.17 + 0.08 * cast, core);
        });
        return b.halo(mx, my, top, 0.5 + 1.2 * cast, coat, (0.35 + 0.35 * cast) * (1 - gone)).shadow(0.8).sinking(gone);
    }

    private static Face hoodFace(Color dark, double opening, double eye, BeingPose pose) {
        return Face.hooded(dark, opening, Face.Eyes.glowing(eye, 0.45, 0.42, HOST_EYES).narrowed(pose.atLeast(RankLook.VETERAN)));
    }

    /** The dark of a helm's slit, {@code tall}, and in it a pair of {@code eyes}: how large, how far apart and how high up. */
    private static Face slitFace(Color dark, double tall, double[] eyes, BeingPose pose) {
        return Face.slit(dark, tall, Face.Eyes.glowing(eyes[0], eyes[1], eyes[2], HOST_EYES).narrowed(pose.atLeast(RankLook.VETERAN)));
    }

    /** Two feet of {@code r} round, {@code out} to each side of the body's middle and {@code ahead} of it. */
    private static void feet(BeingSketch b, BeingPose pose, double ahead, double out, double r, Color boot) {
        for (int side = -1; side <= 1; side += 2) {
            BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
            b.ball(ahead + foot.ahead(), side * out, r * 0.9 + foot.up(), r, boot);
        }
    }

    /** The {@link #feet} of one that runs, each at the end of a leg from {@code hip}, its place on the one side. */
    private static void legs(BeingSketch b, BeingPose pose, double[] hip, double thick, double r, Color leg, Color boot) {
        for (int side = -1; side <= 1; side += 2) {
            BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
            b.limb(hip[0], side * hip[1], hip[2], thick, hip[0] + foot.ahead(), side * hip[1], r + foot.up(), thick * 0.8, leg);
        }
        feet(b, pose, hip[0], hip[1], r, boot);
    }

    /** A block {@code high} on {@code foot}, half {@code across} the being and half {@code along} it. */
    private static void box(BeingSketch b, double[] foot, double high, double across, double along, Color color) {
        double corner = Math.sqrt(2);
        b.cut(foot, new double[] {foot[0], foot[1], foot[2] + high}, new double[] {across * corner, across * corner},
                new double[] {along * corner, along * corner}, 4, color);
    }

    /**
     * A shield round {@code middle}, its {@code turn} how far it faces aside and how far it leans back; its {@code shapes} are its
     * own and that of what is set in it, its {@code tones} those of its edge and back, its face, and what is set in it.
     */
    private static void shield(BeingSketch b, double[] middle, double[] turn, double[][][] shapes, Color[] tones) {
        double[][] shape = shapes[0];
        double[] out = {Math.cos(turn[0]) * Math.cos(turn[1]), Math.sin(turn[0]) * Math.cos(turn[1]), Math.sin(turn[1])};
        b.seated(middle[0], middle[1], 0.8, on -> {
            double[] back = along(middle, out, -0.12);
            List<double[]> front = corners(middle, turn, shape);
            List<double[]> rear = corners(back, turn, shape);
            BeingPoint inside = new BeingPoint(middle[0] - 0.06 * out[0], middle[1] - 0.06 * out[1], middle[2] - 0.06 * out[2]);
            for (int i = 0; i < shape.length; i++) {
                int next = (i + 1) % shape.length;
                on.flatFacet(tones[0], inside, List.of(front.get(i), front.get(next), rear.get(next), rear.get(i)));
            }
            on.flatFacet(tones[0], inside, rear).facet(tones[0], true, inside.x(), inside.y(), inside.z(), front);
            panel(on, along(middle, out, 0.01), turn, scaled(shape, 0.8), tones[1]);
            panel(on, along(middle, out, 0.02), turn, shapes[1], tones[2]);
        });
    }

    /** A flat face of one tone round {@code middle}, turned as a {@link #shield}. */
    private static void panel(BeingSketch b, double[] middle, double[] turn, double[][] shape, Color color) {
        b.facet(color, true, middle[0] - Math.cos(turn[0]) * Math.cos(turn[1]), middle[1] - Math.sin(turn[0]) * Math.cos(turn[1]),
                middle[2] - Math.sin(turn[1]), corners(middle, turn, shape));
    }

    private static List<double[]> corners(double[] middle, double[] turn, double[][] shape) {
        List<double[]> corners = new ArrayList<>(shape.length);
        for (double[] at : shape) {
            double back = -Math.sin(turn[1]) * at[1];
            corners.add(new double[] {middle[0] - Math.sin(turn[0]) * at[0] + Math.cos(turn[0]) * back,
                middle[1] + Math.cos(turn[0]) * at[0] + Math.sin(turn[0]) * back, middle[2] + Math.cos(turn[1]) * at[1]});
        }
        return corners;
    }

    private static double[] along(double[] from, double[] way, double by) {
        return new double[] {from[0] + way[0] * by, from[1] + way[1] * by, from[2] + way[2] * by};
    }

    private static double[][] scaled(double[][] shape, double by) {
        return Arrays.stream(shape).map(at -> new double[] {at[0] * by, at[1] * by}).toArray(double[][]::new);
    }
}
