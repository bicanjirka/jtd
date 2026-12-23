package td.ui.enemy;

import td.ui.being.Being;
import td.ui.being.BeingPainter;
import td.ui.being.BeingSketch;
import td.ui.being.Face;
import td.ui.render.EnemyLook;
import td.ui.render.RankLook;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The host's beasts, who walk beside its soldiers: creatures with eyes of their own, each dying as its material does.
 * Its members: {@link EnemyLook#GOLEM}, {@link EnemyLook#GHOST}, {@link EnemyLook#MITE}, {@link EnemyLook#SALAMANDER},
 * {@link EnemyLook#YETI}, {@link EnemyLook#MAGMA}. A beast's rank grows out of its own stuff (moss, fur, crust, gills,
 * more sheet), never the host's steel; only a Champion may wear its gold.
 */
final class HostBeastBeings {

    /** What the host hangs on a beast it rates highest. */
    private static final Color GOLD = new Color(240, 200, 90);
    private static final double[] UP = {0, 0, 1};
    /** How far the Golem's fists swing with its stride. */
    private static final double SWING = 0.14;
    /** The cracks over the Magma's body: degrees round it from its front, degrees up, and how wide it is there, a row a corner. */
    private static final double[][][] CRACKS = {
        {{30, 20, 12}, {52, 52, 11}, {70, 34, 13}, {104, 46, 10}, {128, 22, 3}},
        {{-28, 24, 12}, {-48, 44, 12}, {-78, 58, 12}, {-98, 32, 12}, {-134, 40, 3}},
        {{104, 46, 10}, {150, 62, 13}, {172, 38, 13}, {158, 14, 3}},
        {{-98, 32, 12}, {-92, 8, 3}}};
    /** The rents down the Magma's chest, as {@link #CRACKS}: to either side, for one light under its eyes would be a mouth. */
    private static final double[][][] CHEST = {
        {{22, 30, 8}, {38, 12, 18}, {22, -4, 20}, {32, -24, 4}},
        {{-20, 14, 5}, {-30, 0, 16}, {-20, -18, 4}}};
    /** How many bumps of fur stand out round the Yeti's body. */
    private static final int TUFTS = 7;
    /** Which way the Salamander's fronds stand: ahead, aside and up, a row a frond. */
    private static final double[][] FRONDS = {{0.05, 0.85, 0.1}, {-0.35, 0.7, 0.75}, {-0.75, 0.3, 1.1}};
    /** The pale of the Mite's collar and of the brood in it. */
    private static final Color BROOD = new Color(246, 226, 184);

    private HostBeastBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.GOLEM, new WalkingDesign(HostBeastBeings::golem, Gait.of(1.8, 0.14)),
                EnemyLook.GHOST, new WalkingDesign(HostBeastBeings::ghost, Gait.of(2.4, 0)),
                EnemyLook.MITE, new WalkingDesign(HostBeastBeings::mite, Gait.of(1.5, 0.12)),
                EnemyLook.SALAMANDER, new WalkingDesign(HostBeastBeings::salamander, Gait.of(1.5, 0.1)),
                EnemyLook.YETI, new WalkingDesign(HostBeastBeings::yeti, Gait.of(1.7, 0.16)),
                EnemyLook.MAGMA, new WalkingDesign(HostBeastBeings::magma, Gait.of(1.7, 0.14)));
    }

    /**
     * A boulder with a face: small bright eyes under a heavy brow, big fists on stone arms, moss on its back, and it falls
     * to stones. Its rank grows its fists and shoulders: pale stones on its shoulders, then larger ones and bigger fists,
     * then crags off its shoulders, gold at their tips on a Champion.
     */
    static Being golem(BeingPose pose) {
        double step = pose.step();
        double rock = 0.04 * step;
        double bob = 0.05 * Math.abs(step);
        Color stone = new Color(150, 140, 125);
        Color foot = new Color(118, 108, 96);
        Color pale = new Color(200, 192, 176);
        BeingSketch b = BeingSketch.smooth();
        double gone = pose.death();
        if (gone > 0) {
            return fallen(b, pose, new Color[] {stone, foot, pale});
        }
        double z = 0.98 + bob;
        double fist = pose.ranked(0.34, 0.34, 0.42, 0.42, 0.48);
        // Its largest fists are darker and its head grows with them, or the three would be alike from behind.
        Color knuckles = pose.atLeast(RankLook.CHAMPION) ? new Color(132, 121, 108) : stone;
        b.seated(0, 0, 0.98, on -> {
            // The feet and arms under the body, which hides where they join it, the fists over it: none ever changes place.
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot at = pose.foot(side > 0 ? 0 : 0.5);
                on.stone(0.06 + at.ahead(), side * 0.64, 0.26 + at.up(), 0.35, foot);
            }
            for (int side = -1; side <= 1; side += 2) {
                double y = side * 0.78 + rock;
                on.stoneLimb(0, y * 0.8, z + 0.3, 0.24, 0.4 - SWING * step * side, y, 1.2 + bob, 0.22, foot);
            }
            on.stone(0, rock, z, 0.82, stone);
            for (int side = -1; side <= 1; side += 2) {
                on.stone(0.5 - SWING * step * side, side * 0.78 + rock, 1.2 + bob, fist, knuckles);
            }
            moss(on, pose, rock, z);
            double shoulder = shoulderOf(pose);
            for (int side = -1; side <= 1; side += 2) {
                if (pose.atLeast(RankLook.SOLDIER)) {
                    on.stone(-0.2, rock + side * (0.54 + 0.8 * shoulder), z + 0.48, shoulder, pale);
                }
                crag(on, pose, side, rock, z, stone);
            }
            double head = pose.ranked(0.48, 0.48, 0.48, 0.48, 0.55);
            double socket = pose.ranked(0.56, 0.56, 0.56, 0.56, 0.68);
            on.stoneHead(0.32, rock, z + 0.52, head, stone, Face.hooded(new Color(52, 46, 42), socket,
                    Face.Eyes.glowing(0.13, 0.42, 0.42, new Color(255, 196, 96)).narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, 0.32, rock, z + 0.52, 0.48);
        });
        return b.shadow(0.95).done();
    }

    private static double shoulderOf(BeingPose pose) {
        return pose.ranked(0, 0.3, 0.37, 0.37, 0.37);
    }

    /** What lies on the Golem's back: its moss, or what an affix puts there. */
    private static void moss(BeingSketch b, BeingPose pose, double rock, double z) {
        if (!AffixLooks.onBack(b, pose, new double[] {-0.34, rock, z + 0.7}, 0.35, 0.36, 0.5)) {
            Color moss = new Color(128, 166, 88);
            b.limb(-0.4, 0.3 + rock, z + 0.6, 0.2, -0.42, -0.02 + rock, z + 0.64, 0.25, moss)
                    .ball(-0.5, -0.36 + rock, z + 0.5, 0.13, moss);
        }
    }

    /** A broad broken crag off the Golem's shoulder with a stump beside it, leaning back; it lies down as the Golem falls. */
    private static void crag(BeingSketch b, BeingPose pose, double side, double rock, double z, Color stone) {
        if (!pose.atLeast(RankLook.ELITE)) {
            return;
        }
        boolean champion = pose.atLeast(RankLook.CHAMPION);
        double high = pose.ranked(0, 0, 0, 1.3, 1.65) * (1 - 0.7 * pose.death());
        b.cut(-0.5, rock + side * 1.0, z + 0.4, 0.3, -0.66, rock + side * 1.2, z + 0.62 * high, 0.17, 5, stone)
                .horn(new double[] {-0.38, rock + side * 0.62, z + 0.5}, 0.46,
                        new double[] {-0.84, rock + side * 0.92, z + high}, 0.22, 5, stone, 0.22, champion ? GOLD : stone);
    }

    /** The Golem's stones rolling apart as it falls, with all its rank grew and an affix laid on it, in its {@code tones}. */
    private static Being fallen(BeingSketch b, BeingPose pose, Color[] tones) {
        double gone = pose.death();
        double[][] stones = {{0.1, 0.45, 0.2, 0.3}, {0.1, -0.45, 0.2, 0.3}, {0.3, 0.95, 0.5, 0.34}, {0.3, -0.95, 0.5, 0.34},
            {-0.3, 0.25, 0.9, 0.5}, {-0.2, -0.35, 0.8, 0.46}, {0.35, 0.05, 0.85, 0.48}, {0.25, 0, 1.45, 0.4}};
        for (double[] s : stones) {
            double far = Math.max(0.2, Math.hypot(s[0], s[1]));
            double away = 1 + 0.75 * gone / far;
            b.stone(s[0] * away, s[1] * away, Math.max(s[3] * 0.6, s[2] * (1 - gone)), s[3] * (1 - 0.25 * gone),
                    s[3] > 0.45 ? tones[0] : tones[1]);
        }
        for (int side = -1; side <= 1; side += 2) {
            if (pose.atLeast(RankLook.SOLDIER)) {
                b.stone(-0.1 - 0.4 * gone, side * (0.8 + 0.6 * gone), 1.46 - 1.26 * gone, shoulderOf(pose), tones[2]);
            }
            crag(b, pose, side * (1 + 0.9 * gone), 0, 0.98 - 1.2 * gone, tones[0]);
        }
        moss(b, pose, 0, 0.98 - 1.3 * gone);
        AffixLooks.onHead(b, pose, 0.25 + 0.4 * gone, 0, 1.45 - 1.4 * gone, 0.44);
        return b.shadow(0.9 + 0.5 * gone).done();
    }

    /**
     * A little sheet ghost afloat: a round head on a bell of sheet, arm nubs, a hem that ripples, and its sheet trailing off behind
     * it. Its rank grows its sheet: a second, bluish hem flares out under it, then a broader one, then its
     * arms reach out before it in long sleeves, longer with a gold band before the hands on a Champion. As it dies it thins and rises.
     */
    private static Being ghost(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        double wave = pose.phase(1);
        double thin = 1 - 0.55 * gone;
        double up = 1.6 * gone;
        double sway = Math.sin(wave - 1);
        Color sheet = new Color(226, 228, 236);
        BeingSketch b = BeingSketch.smooth().hover(pose.hover() + 0.14 * cast);
        double reach = pose.ranked(0.32, 0.32, 0.32, 0.14, 0.14);
        double raised = pose.ranked(0, 0, 0, 0.34, 0.54);
        double cuff = pose.ranked(0.17, 0.17, 0.17, 0.21, 0.21);
        b.seated(0, 0, 0.7, on -> {
            if (pose.atLeast(RankLook.SOLDIER)) {
                double wide = pose.ranked(0, 0.85, 0.94, 0.94, 0.94) * thin;
                double far = pose.ranked(0, 0.02, 0.1, 0.1, 0.1);
                on.bend(new double[] {0.02, 0, 0.6 + up, wide}, new double[] {-0.44 - far, 0.1 * sway, 0.7 + 0.8 * up, 0.52 * wide},
                        new double[] {-0.66 - far, -0.15 * sway, 0.84 + 0.8 * up, 0.34 * thin}, new Color(170, 190, 230), 0, sheet);
            }
            hem(on, wave, 0.52, 0.36 + up, 0.27 * thin, sheet);
            for (int side = -1; side <= 1; side += 2) {
                double z = 0.86 + raised + 0.5 * cast + up;
                double[] hand = {pose.ranked(0.36, 0.36, 0.36, 0.8, 0.9) + 0.1 * cast, side * (0.56 + reach) * thin, z};
                on.bend(new double[] {0.1, side * 0.48 * thin, 0.84 + up, 0.27 * thin},
                        new double[] {pose.ranked(0.24, 0.24, 0.24, 0.5, 0.6), side * (0.56 + 0.7 * reach) * thin,
                            0.84 + 0.35 * raised + 0.25 * cast + up, 0.23 * thin},
                        new double[] {hand[0], hand[1], hand[2], cuff * thin}, sheet, pose.atLeast(RankLook.CHAMPION) ? 0.25 : 0, GOLD);
                // Its hand out of the cuff, which leaves the gold a band.
                if (pose.atLeast(RankLook.CHAMPION)) {
                    on.ball(hand[0], hand[1], hand[2] + 0.06, 0.23 * thin, sheet);
                }
            }
            // Bent, though it is short: so its bell runs into its trail with no roll between, and stays bright under its head.
            on.bend(new double[] {0.02, 0, 0.66 + up, 0.77 * thin}, new double[] {-0.15, 0, 0.67 + up, 0.68 * thin},
                    new double[] {-0.34, 0, 0.68 + up, 0.54 * thin}, sheet, 0, sheet);
            on.bend(new double[] {-0.31, 0, 0.68 + up, 0.55 * thin}, new double[] {-0.62, 0.08 * sway, 0.7 + 0.8 * up, 0.44 * thin},
                    new double[] {-0.7, -0.2 * sway, 0.92 + 0.8 * up, 0.3 * thin}, sheet, 0, sheet);
            AffixLooks.onBack(on, pose, new double[] {-0.68, 0, 1.12 + up}, 0.5, 0.27, 0.36);
            // Thin sheet over a light: its shade stays pale, so that the eyes are told in it. They stay round at every rank, high and
            // close: narrowed or apart, the near one lies where a snout ends and is taken for a nose from the side.
            on.lamp(0.08, 0, 1.16 + up, 0.74 * thin, new Color(222, 230, 252))
                    .sheerHead(0.08, 0, 1.16 + up, 0.74 * thin, sheet, 0.3, Face.bare(Face.Eyes.dark(0.21 * thin, 0.4, 0.44, new Color(44, 44, 70))));
            AffixLooks.onHead(on, pose, 0.08, 0, 1.22 + up, 0.63 * thin);
        });
        return b.shadow(0.34 * (1 - 0.6 * gone)).done();
    }

    /** The scallops of a hem {@code out} from the Ghost's middle, a ripple running round it. */
    private static void hem(BeingSketch b, double wave, double out, double z, double r, Color color) {
        int lobes = 8;
        for (int i = 0; i < lobes; i++) {
            double a = 2 * Math.PI * (i + 0.5) / lobes;
            b.ball(-0.04 + out * Math.cos(a), out * Math.sin(a), z + 0.09 * Math.sin(wave + 2 * a), r, color);
        }
    }

    /**
     * A tiny round bug: a domed tan back with one dark stripe across it, a light head with two dark eyes, quick little legs. Its
     * rank grows its jaws: a pale collar, then a broader one with jaws and narrowed eyes, then jaws bent round before it, gold at
     * their points on a Champion. As it dies its shell splits and the brood inside shows.
     */
    private static Being mite(BeingPose pose) {
        double gone = pose.death();
        double bob = 0.04 * Math.abs(pose.step());
        Color shell = new Color(200, 146, 82);
        Color stripe = new Color(88, 54, 26);
        Color leg = new Color(156, 104, 58);
        Color head = new Color(238, 192, 126);
        BeingSketch b = BeingSketch.smooth();
        if (gone > 0) {
            return burst(b, pose, shell, head, stripe);
        }
        double z = 0.52 + bob;
        b.seated(0, 0, 0.5, on -> {
            legs(on, pose, new double[] {0.32, -0.42}, new double[] {0.4, 0.4 + bob, 0.14}, new double[] {0.78, 0.13, 0.14}, leg);
            jaws(on, pose, 0.62, 0.48 + bob);
            on.ball(-0.16, 0, z, 0.72, shell).stripe(-0.16, 0, z, 0.72, -0.24, 0.06, stripe);
            AffixLooks.onBack(on, pose, new double[] {-0.28, 0, z + 0.68}, 0.15, 0.3, 0.36);
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.5, 0.64, 0.64, 0.64);
                on.limb(0.36, -out, 0.44 + bob, 0.2, 0.36, out, 0.44 + bob, 0.2, BROOD);
            }
            on.head(0.6, 0, 0.5 + bob, 0.45, head, Face.bare(Face.Eyes.dark(0.16, 0.56, 0.42, new Color(46, 26, 14))
                    .narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, 0.58, 0, 0.54 + bob, 0.42);
        });
        return b.shadow(0.8).done();
    }

    /**
     * Four short legs at a trot, from the {@code hips} ahead and behind: each from {@code root} to {@code foot}, how far aside, how
     * high and how thick it is there.
     */
    private static void legs(BeingSketch b, BeingPose pose, double[] hips, double[] root, double[] foot, Color color) {
        for (int side = -1; side <= 1; side += 2) {
            for (int end = 0; end < hips.length; end++) {
                BeingPose.Foot at = pose.foot(side > 0 == (end == 0) ? 0 : 0.5);
                b.limb(hips[end], side * root[0], root[1], root[2], hips[end] + at.ahead(), side * foot[0], foot[1] + at.up(), foot[2], color);
            }
        }
    }

    /** The Mite's shell splitting behind its head, the brood inside showing, with all its rank grew and an affix laid on it. */
    private static Being burst(BeingSketch b, BeingPose pose, Color shell, Color head, Color stripe) {
        double gone = pose.death();
        double shrink = 1 - 0.35 * gone;
        double back = -0.16 - 0.7 * gone;
        double fore = 0.36 + 0.5 * gone;
        double z = 0.52 - 0.22 * gone;
        for (int i = -1; i <= 1; i++) {
            b.ball(-0.02 + 0.12 * i, 0.4 * i, 0.2 + 0.2 * gone, 0.22 * Math.min(1, 2 * gone), BROOD);
        }
        b.seated(back, 0, z, on -> {
            double r = 0.72 * shrink;
            on.ball(back, 0, z, r, shell).stripe(back, 0, z, r, -0.24 * shrink, 0.06 * shrink, stripe);
            AffixLooks.onBack(on, pose, new double[] {back - 0.12, 0, z + 0.95 * r}, 0.15, 0.3, 0.36);
        });
        b.seated(fore, 0, z + 0.1, on -> {
            jaws(on, pose, fore + 0.26, z);
            on.ball(fore, 0, z, 0.42 * shrink, shell);
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.5, 0.64, 0.64, 0.64) * shrink;
                on.limb(fore, -out, z - 0.06, 0.2 * shrink, fore, out, z - 0.06, 0.2 * shrink, BROOD);
            }
            on.ball(fore + 0.24, 0, z, 0.45 * shrink, head);
            AffixLooks.onHead(on, pose, fore + 0.22, 0, z + 0.03, 0.42 * shrink);
        });
        return b.shadow(0.8 + 0.3 * gone).done();
    }

    /** The Mite's jaws from its head round ({@code x}, {@code z}), laid under it. */
    private static void jaws(BeingSketch b, BeingPose pose, double x, double z) {
        if (!pose.atLeast(RankLook.VETERAN)) {
            return;
        }
        Color horn = new Color(150, 78, 34);
        double far = pose.ranked(0, 0, 0.36, 0.7, 0.95);
        double thick = pose.ranked(0, 0, 0.13, 0.16, 0.18);
        for (int side = -1; side <= 1; side += 2) {
            b.bend(new double[] {x + 0.2, side * 0.26, z, thick}, new double[] {x + 0.32 + 0.5 * far, side * (0.3 + 0.35 * far), z + 0.1, thick * 0.9},
                    new double[] {x + 0.4 + far, side * 0.22, z + 0.2, 0.03}, horn, pose.atLeast(RankLook.CHAMPION) ? 0.25 : 0, GOLD);
        }
    }

    /**
     * A plump little lizard low to the ground: a big round head, a yellow stripe down its back, a swaying tail. Its rank grows its
     * gills: a pale frill behind its head, then a broader one, spots and narrowed eyes, then red fronds risen off it, taller with
     * gold ends on a Champion.
     */
    private static Being salamander(BeingPose pose) {
        double cast = pose.cast();
        double wriggle = 0.13 * pose.step();
        Color hide = new Color(240, 134, 72);
        Color stripe = new Color(255, 216, 70);
        Color foot = new Color(206, 98, 52);
        double hz = 0.56 + 0.15 * cast;
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.36, on -> {
            legs(on, pose, new double[] {0.3, -0.46}, new double[] {0.26, 0.3, 0.16}, new double[] {0.64, 0.15, 0.16}, foot);
            on.bend(new double[] {-0.4, -wriggle, 0.32, 0.38}, new double[] {-0.98, wriggle * 1.5, 0.22, 0.22},
                    new double[] {-1.5, -wriggle * 0.8, 0.2, 0.06}, hide, 0, hide);
            on.limb(-0.46, -wriggle, 0.36, 0.42, 0.3, wriggle, 0.4, 0.45, hide);
            on.mark(stripe, 0.19, UP, backline(wriggle));
            if (pose.atLeast(RankLook.VETERAN)) {
                for (int side = -1; side <= 1; side += 2) {
                    on.lamp(-0.42, side * 0.27 - wriggle, 0.62, 0.08, stripe).lamp(-0.08, side * 0.29, 0.66, 0.08, stripe);
                }
            }
            AffixLooks.onBack(on, pose, new double[] {-0.22, -wriggle * 0.4, 0.84}, 0, 0.27, 0.32);
            gills(on, pose, wriggle, hz);
            on.head(0.7, wriggle, hz, 0.5, hide, Face.bare(Face.Eyes.dark(0.15, 0.55, 0.42, new Color(48, 26, 18))
                    .narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, 0.68, wriggle, hz + 0.05, 0.45);
        });
        if (cast > 0) {
            b.halo(0, 0, 0.5, 0.8 + 0.9 * cast, stripe, 0.5 * cast);
        }
        return b.shadow(0.8).sinking(pose.death());
    }

    /** The Salamander's stripe along its spine, one smooth curve however it wriggles. */
    private static double[] backline(double wriggle) {
        int points = 9;
        double[] path = new double[3 * points];
        for (int i = 0; i < points; i++) {
            double along = (double) i / (points - 1);
            path[3 * i] = -1.0 + 1.3 * along;
            path[3 * i + 1] = wriggle * (1.2 - 7.4 * along + 7.2 * along * along);
            path[3 * i + 2] = 0.44 + 0.4 * Math.sin(Math.PI / 2 * Math.min(1, 1.6 * along));
        }
        return path;
    }

    private static void gills(BeingSketch b, BeingPose pose, double wriggle, double hz) {
        if (!pose.atLeast(RankLook.SOLDIER)) {
            return;
        }
        double wide = pose.ranked(0, 0.46, 0.6, 0.6, 0.6);
        double risen = pose.ranked(0, 0, 0, 0.62, 0.9);
        for (int side = -1; side <= 1; side += 2) {
            if (risen > 0) {
                for (double[] frond : FRONDS) {
                    b.horn(new double[] {0.42, side * 0.3 + wriggle, hz + 0.12}, 0.17, new double[] {0.42 + frond[0] * risen,
                        side * (0.4 + frond[1] * risen) + wriggle, hz + 0.12 + frond[2] * risen}, 0.04, 4, new Color(222, 74, 70),
                            pose.atLeast(RankLook.CHAMPION) ? 0.18 : 0, GOLD);
                }
            }
            b.limb(0.34, side * 0.2 + wriggle, hz, 0.22, 0.3, side * wide + wriggle, hz + 0.02, 0.17, new Color(255, 204, 168));
        }
    }

    /**
     * A fluffy snow beast: one big round body, a head forward with pale eyes in a dark blue face, arms in mitts. Its rank grows its
     * coat and horns: a white ruff over its shoulders, then a broader one, bigger mitts and narrowed eyes, then a ram's
     * two curled horns, thicker with gold tips on a Champion.
     */
    private static Being yeti(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double low = 1 - 0.18 * cast;
        double sway = 0.04 * step;
        double bob = 0.05 * Math.abs(step);
        Color fur = new Color(204, 234, 253);
        Color ruff = new Color(248, 253, 255);
        Color mitt = new Color(92, 126, 178);
        double z = (0.92 + bob) * low;
        double hz = (1.42 + bob) * low;
        double fist = pose.ranked(0.27, 0.27, 0.34, 0.34, 0.38);
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.9, on -> {
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot at = pose.foot(side > 0 ? 0 : 0.5);
                on.ball(0.06 + at.ahead(), side * 0.42, 0.24 + at.up(), 0.28, mitt);
            }
            for (int side = -1; side <= 1; side += 2) {
                double handX = 0.3 - 0.12 * step * side * (1 - cast) + 0.34 * cast;
                double handY = side * (0.88 - 0.5 * cast) + sway;
                double handZ = (0.72 + bob + 0.2 * cast) * low;
                on.limb(-0.06, side * 0.66 + sway, (1.2 + bob) * low, 0.3, handX, handY, handZ + 0.1, 0.26, fur)
                        .ball(handX + 0.08, handY, handZ - 0.08, fist, mitt);
            }
            for (int i = 0; i < TUFTS; i++) {
                double a = 2 * Math.PI * (i + 0.5) / TUFTS;
                on.ball(-0.14 + 0.6 * Math.cos(a), sway + 0.6 * Math.sin(a), z - 0.3, 0.34, fur);
            }
            on.ball(-0.14, sway, z, 0.8, fur);
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.6, 0.74, 0.74, 0.74);
                double thick = pose.ranked(0, 0.29, 0.35, 0.35, 0.35);
                for (int i = -2; i <= 2; i++) {
                    on.ball(-0.02 - 0.06 * (2 - Math.abs(i)), sway + out * i / 2, z + 0.5 - 0.05 * i * i, thick, ruff);
                }
            }
            AffixLooks.onBack(on, pose, new double[] {-0.52, sway, z + 0.68}, 0.4, 0.34, 0.46);
            on.bend(new double[] {0.24, sway, hz + 0.4, 0.3}, new double[] {0.02, sway, hz + 0.62, 0.22}, new double[] {-0.32, sway, hz + 0.62, 0.04}, fur, 0, fur);
            on.head(0.4, sway, hz, 0.58, fur, Face.hooded(new Color(46, 72, 118), 0.78,
                            Face.Eyes.glowing(0.14, 0.52, 0.66, new Color(236, 248, 255)).narrowed(pose.atLeast(RankLook.VETERAN))));
            horns(on, pose, sway, hz);
            AffixLooks.onHead(on, pose, 0.38, sway, hz + 0.1, 0.52);
        });
        if (cast > 0) {
            b.halo(0, 0, 0.9, 0.9 + 0.8 * cast, fur, 0.45 * cast);
        }
        return b.shadow(0.95).sinking(pose.death());
    }

    private static void horns(BeingSketch b, BeingPose pose, double sway, double hz) {
        if (!pose.atLeast(RankLook.ELITE)) {
            return;
        }
        double far = pose.ranked(0, 0, 0, 0.85, 1);
        double thick = pose.ranked(0, 0, 0, 0.15, 0.19);
        Color horn = new Color(240, 226, 192);
        Color edge = new Color(104, 82, 66);
        for (int side = -1; side <= 1; side += 2) {
            // Its dark edge first, whole, so that each turn of it is told from the other and from the pale coat.
            for (double rim : new double[] {0.055, 0}) {
                Color tone = rim > 0 ? edge : horn;
                double[] back = {0.3 - 0.52 * far, side * (0.4 + 0.3 * far) + sway, hz + 0.12, thick + rim};
                b.bend(new double[] {0.4, side * 0.3 + sway, hz + 0.5, 0.95 * thick + rim},
                        new double[] {0.34 - 0.34 * far, side * (0.3 + 0.16 * far) + sway, hz + 0.44, 1.05 * thick + rim}, back, tone, 0, tone)
                        .bend(back, new double[] {0.24 - 0.2 * far, side * (0.5 + 0.34 * far) + sway, hz - 0.06, 0.72 * thick + rim},
                                new double[] {0.16 + 0.26 * far, side * (0.5 + 0.25 * far) + sway, hz - 0.04, 0.03 + rim}, tone,
                                rim == 0 && pose.atLeast(RankLook.CHAMPION) ? 0.4 : 0, GOLD);
            }
        }
    }

    /**
     * A creature of cooled lava: dark-red boulders split by cracks that glow brighter and
     * dimmer with its stride, ember eyes. Its rank grows the crust on its back: a collar of brown stones, then a broader one, larger fists
     * and narrowed eyes, then two uneven chimneys with fire in them, taller with gold lips on a Champion. As it dies its stones roll apart and go out.
     */
    private static Being magma(BeingPose pose) {
        double step = pose.step();
        double gone = pose.death();
        double cast = pose.cast();
        double alive = 1 - gone;
        double pulse = 0.5 + 0.5 * Math.cos(pose.phase(1));
        double rock = 0.03 * step * alive;
        double bob = 0.05 * Math.abs(step);
        Color body = new Color(134, 48, 42);
        Color deep = new Color(108, 40, 38);
        Color ash = new Color(64, 48, 46);
        Color glow = BeingPainter.mix(BeingPainter.mix(new Color(248, 112, 34), new Color(255, 170, 60), 0.6 * pulse + cast), ash, gone);
        double apart = 1 + 0.8 * gone;
        double drop = 1 - 0.55 * gone;
        double z = (0.94 + bob) * drop;
        double fist = pose.ranked(0.33, 0.33, 0.4, 0.4, 0.45);
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.9, on -> {
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot at = pose.foot(side > 0 ? 0 : 0.5);
                on.stone((0.04 + at.ahead() * alive) * apart, side * 0.5 * apart, 0.24 * drop + at.up() * alive, 0.3, deep);
            }
            for (int side = -1; side <= 1; side += 2) {
                double handX = 0.42 - 0.12 * step * side * alive;
                double handY = side * (0.9 * apart) + rock;
                if (gone == 0) {
                    on.stoneLimb(-0.02, side * 0.62 + rock, z + 0.3, 0.27, handX, handY, 0.8 + bob, 0.22, deep);
                }
                on.stone(handX * apart, handY, (0.74 + bob) * drop, fist, body);
            }
            double[] middle = {-0.1 * apart, rock, z};
            double r = 0.84 * (1 - 0.2 * gone);
            on.stone(middle[0], middle[1], middle[2], r, body);
            for (double[][] crack : CRACKS) {
                crack(on, middle, 0.95 * r, glow, crack);
            }
            for (double[][] crack : CHEST) {
                crack(on, middle, 0.96 * r, glow, crack);
            }
            vents(on, pose, rock, z, glow);
            on.stoneHead(0.08 * apart, rock, (1.64 + bob) * drop, 0.46, body, Face.bare(Face.Eyes.glowing(0.13, 0.42, 0.42,
                    BeingPainter.mix(new Color(255, 238, 176), ash, gone)).narrowed(pose.atLeast(RankLook.VETERAN))));
            AffixLooks.onHead(on, pose, 0.08 * apart, rock, (1.7 + bob) * drop, 0.52);
        });
        if (gone == 0) {
            b.halo(0, 0, 0.85, 1.1 + 0.8 * cast, new Color(255, 120, 40), 0.2 + 0.06 * pulse + 0.3 * cast);
        }
        return b.shadow(0.95 + 0.4 * gone).done();
    }

    /** What the crust on the Magma's back has grown to: stones of ash, on the highest ranks two uneven chimneys, fire in their mouths. */
    private static void vents(BeingSketch b, BeingPose pose, double rock, double z, Color glow) {
        double settled = 1 - pose.death();
        Color crust = new Color(116, 76, 54);
        double thick = pose.ranked(0, 0.24, 0.29, 0.29, 0.29);
        if (!AffixLooks.onBack(b, pose, new double[] {-0.66, rock, z + 0.58 * settled}, 0.6, 0.28, 0.36) && pose.atLeast(RankLook.SOLDIER)) {
            b.stone(-0.58, rock, z + 0.52 * settled, thick * 1.1, crust);
        }
        if (!pose.atLeast(RankLook.SOLDIER)) {
            return;
        }
        double wide = pose.ranked(0, 0.5, 0.64, 0.64, 0.64);
        for (int side = -1; side <= 1; side += 2) {
            if (!pose.atLeast(RankLook.ELITE)) {
                b.stone(-0.34, rock + side * wide, z + 0.5 * settled, thick, crust);
                continue;
            }
            double high = pose.ranked(0, 0, 0, 0.6, 0.92) * (side > 0 ? 0.25 : 1) * settled;
            double[] mouth = {-0.68, rock + side * 0.86, z + 0.4 * settled + high};
            double lip = pose.ranked(0, 0, 0, 0.27, 0.33) * (side > 0 ? 0.6 : 1);
            b.cut(-0.3, rock + side * 0.58, z + 0.3 * settled, 0.4, mouth[0], mouth[1], mouth[2], lip, 7, crust);
            disc(b, mouth, lip, pose.atLeast(RankLook.CHAMPION) ? GOLD : crust);
            disc(b, new double[] {mouth[0], mouth[1], mouth[2] + 0.02}, 0.66 * lip, glow);
        }
    }

    /** A flat round of light lying level round {@code middle}. */
    private static void disc(BeingSketch b, double[] middle, double r, Color color) {
        List<double[]> corners = new ArrayList<>();
        int sides = 10;
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides;
            corners.add(new double[] {middle[0] + r * Math.cos(a), middle[1] + r * Math.sin(a), middle[2]});
        }
        b.facet(color, true, middle[0], middle[1], middle[2] - 1, corners);
    }

    /** A jagged line of fire over a ball of {@code r} round {@code middle}, through {@code path} (degrees round it from its front, and up). */
    private static void crack(BeingSketch b, double[] middle, double r, Color glow, double[][] path) {
        for (int i = 0; i + 1 < path.length; i++) {
            double[] from = path[i];
            double[] to = path[i + 1];
            double round = (to[0] - from[0]) * Math.cos(Math.toRadians((from[1] + to[1]) / 2));
            double rise = to[1] - from[1];
            double length = Math.hypot(round, rise);
            double half0 = from[2] / 2;
            double half1 = to[2] / 2;
            double across = -rise / length / Math.cos(Math.toRadians((from[1] + to[1]) / 2));
            double along = round / length;
            b.facet(glow, true, middle[0], middle[1], middle[2], List.of(
                    onBall(middle, r, from[0] + across * half0, from[1] + along * half0),
                    onBall(middle, r, to[0] + across * half1, to[1] + along * half1),
                    onBall(middle, r, to[0] - across * half1, to[1] - along * half1),
                    onBall(middle, r, from[0] - across * half0, from[1] - along * half0)));
        }
    }

    private static double[] onBall(double[] middle, double r, double round, double up) {
        double a = Math.toRadians(round);
        double e = Math.toRadians(up);
        return new double[] {middle[0] + r * Math.cos(a) * Math.cos(e), middle[1] + r * Math.sin(a) * Math.cos(e), middle[2] + r * Math.sin(e)};
    }
}
