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

    private HostBeastBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.GOLEM, new WalkingDesign(HostBeastBeings::golem, Gait.of(1.8, 0.14)),
                EnemyLook.GHOST, new WalkingDesign(HostBeastBeings::ghost, Gait.of(2.4, 0)),
                EnemyLook.MITE, new WalkingDesign(HostBeastBeings::mite, Gait.of(2.4, 0)),
                EnemyLook.SALAMANDER, new WalkingDesign(HostBeastBeings::salamander, Gait.of(2.4, 0)),
                EnemyLook.YETI, new WalkingDesign(HostBeastBeings::yeti, Gait.of(2.4, 0)),
                EnemyLook.MAGMA, new WalkingDesign(HostBeastBeings::magma, Gait.of(2.4, 0)));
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

    /** A little sheet ghost: one pale bell swept up into a round head, big dark eyes, arm nubs, a hem that ripples. */
    static Being ghost(BeingPose pose) {
        double wave = 2 * Math.PI * pose.gait();
        double gone = pose.death();
        double cast = pose.cast();
        double up = 2.2 * gone;
        double spread = 1 + 0.6 * gone;
        double thin = 1 - 0.4 * gone;
        Color sheet = new Color(222, 224, 230);
        Color eye = new Color(44, 44, 70);
        Color hem = pose.atLeast(RankLook.CHAMPION) ? GOLD : sheet;
        BeingSketch b = new BeingSketch().hover(0.5 + 0.06 * Math.sin(wave) + 0.16 * cast);
        if (pose.atLeast(RankLook.VETERAN)) {
            double lag = wave - 1;
            b.limb(-0.46 * spread, 0, 0.62 + up * 0.7, 0.32 * thin, -1.1 * spread, 0.16 * Math.sin(lag),
                    0.42 + 0.06 * Math.sin(lag) + up * 0.9, 0.12 * thin, sheet);
        }
        int lobes = 5;
        for (int i = 0; i < lobes; i++) {
            double a = 2 * Math.PI * (i + 0.5) / lobes;
            double rise = 0.07 * Math.sin(wave + 2 * Math.PI * i / lobes);
            b.ball((-0.04 + 0.64 * Math.cos(a)) * spread, 0.64 * Math.sin(a) * spread, 0.36 + rise + up * (0.5 + 0.12 * i),
                    0.25 * thin, hem);
        }
        b.limb(-0.04 * spread, 0, 0.45 + up * 0.8, 0.76 * thin, 0.02, 0, 1.48 + up * 1.1, 0.7 * thin, sheet);
        double raise = pose.atLeast(RankLook.ELITE) ? 0.3 : 0;
        for (int side = -1; side <= 1; side += 2) {
            b.limb(0.08, side * 0.64 * spread, 1.08 + up, 0.2 * thin, 0.4, side * 0.92 * spread, 1.06 + raise + 0.24 * cast + up,
                    0.16 * thin, sheet);
        }
        b.head(0.04, 0, 1.7 + up * 1.15, 0.7 * thin, sheet, Face.bare(Face.Eyes.dark(0.17, 0.36, 0.38, eye)));
        if (cast > 0) {
            b.halo(0.04, 0, 1.1, 0.9 + 1.0 * cast, new Color(196, 220, 255), 0.5 * cast);
        }
        return b.shadow(0.7 * (1 - 0.6 * gone)).done();
    }

    /** A tiny round bug: a domed tan back with one dark stripe across it, two dot eyes, quick little legs. */
    private static Being mite(BeingPose pose) {
        double step = pose.step();
        double gone = pose.death();
        Color shell = new Color(190, 140, 80);
        Color stripe = new Color(95, 62, 30);
        Color leg = new Color(70, 46, 24);
        Color pale = new Color(240, 220, 176);
        BeingSketch b = new BeingSketch();
        if (gone > 0) {
            // The shell splits along its stripe and the brood inside shows.
            double apart = 0.7 * gone;
            double shrink = 1 - 0.3 * gone;
            b.ball(0.24 + apart, 0, 0.4 - 0.2 * gone, 0.54 * shrink, shell)
                    .ball(-0.4 - apart, 0, 0.4 - 0.2 * gone, 0.56 * shrink, shell);
            for (int i = -1; i <= 1; i++) {
                b.ball(-0.08 + 0.12 * i, 0.4 * i, 0.2 + 0.2 * gone, 0.2 * Math.min(1, 2 * gone), pale);
            }
            return b.shadow(0.8 + 0.3 * gone).done();
        }
        for (int side = -1; side <= 1; side += 2) {
            b.ball(0.3 + 0.18 * step * side, side * 0.6, 0.1, 0.16, leg)
                    .ball(-0.36 - 0.18 * step * side, side * 0.6, 0.1, 0.16, leg);
        }
        b.limb(-0.34, 0, 0.4 + 0.03 * Math.abs(step), 0.6, 0.06, 0, 0.42 + 0.03 * Math.abs(step), 0.64, shell)
                .head(0.66, 0, 0.32, 0.38, stripe, Face.bare(Face.Eyes.glowing(0.13, 0.5, 0.3, pale)))
                .mark(pose.atLeast(RankLook.CHAMPION) ? GOLD : stripe, 0.28, UP, -0.12, -0.6, 0.8, -0.12, 0, 1.08, -0.12, 0.6, 0.8);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.mark(pale, 0.26, UP, -0.58, -0.26, 0.9, -0.6, -0.22, 0.9).mark(pale, 0.26, UP, -0.58, 0.26, 0.9, -0.6, 0.22, 0.9);
        }
        if (pose.atLeast(RankLook.ELITE)) {
            for (int side = -1; side <= 1; side += 2) {
                b.limb(0.82, side * 0.14, 0.58, 0.07, 1.06, side * 0.38, 0.9, 0.06, stripe);
            }
        }
        return b.shadow(0.85).done();
    }

    /** A plump little lizard low to the ground: a big round head, a yellow stripe down its back, a swaying tail. */
    static Being salamander(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double wr = 0.14 * step;
        Color hide = new Color(239, 132, 73);
        Color belly = new Color(214, 104, 56);
        Color stripe = new Color(255, 215, 60);
        Color foot = new Color(196, 88, 46);
        Color eye = new Color(48, 26, 18);
        BeingSketch b = new BeingSketch();
        for (int side = -1; side <= 1; side += 2) {
            b.ball(0.38 + 0.18 * step * side, side * 0.5 + wr, 0.1, 0.15, foot)
                    .ball(-0.42 - 0.18 * step * side, side * 0.5 - wr, 0.1, 0.15, foot);
        }
        double tipX = -1.42;
        double tipY = -wr * 0.4;
        b.limb(-0.5, -wr, 0.26, 0.3, -1.0, wr * 1.6, 0.18, 0.18, belly)
                .limb(-1.0, wr * 1.6, 0.18, 0.18, tipX, tipY, 0.14, 0.08, belly)
                .limb(-0.5, -wr, 0.32, 0.4, 0.3, wr, 0.36, 0.42, hide)
                .mark(stripe, 0.17, UP, -0.74, wr * 0.4, 0.62, -0.5, -wr, 0.72, 0.18, wr * 0.8, 0.77);
        if (pose.atLeast(RankLook.VETERAN)) {
            for (int side = -1; side <= 1; side += 2) {
                b.ball(-0.34, side * 0.34 - wr, 0.5, 0.09, stripe).ball(0.04, side * 0.36, 0.54, 0.09, stripe);
            }
            if (!pose.atLeast(RankLook.CHAMPION)) {
                b.ball(tipX, tipY, 0.16, 0.1, stripe);
            }
        }
        double hz = 0.52 + 0.15 * cast;
        if (pose.atLeast(RankLook.ELITE)) {
            Color gill = pose.atLeast(RankLook.CHAMPION) ? GOLD : new Color(222, 72, 70);
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 3; i++) {
                    double a = Math.toRadians(-10 + 40 * i);
                    b.limb(0.6, side * 0.36 + wr, hz + 0.04, 0.11, 0.56 - 0.28 * Math.cos(a), side * 0.62 + wr,
                            hz + 0.06 + 0.28 * Math.sin(a), 0.04, gill);
                }
            }
        }
        b.head(0.72, wr, hz, 0.46, hide, Face.bare(Face.Eyes.dark(0.13, 0.55, 0.42, eye)));
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.lamp(tipX, tipY, 0.3, 0.13, stripe).halo(tipX, tipY, 0.3, 0.55, new Color(255, 160, 60), 0.6);
        }
        if (cast > 0) {
            b.halo(0, 0, 0.5, 0.8 + 0.9 * cast, stripe, 0.5 * cast);
        }
        b.shadow(0.95);
        return b.sinking(pose.death());
    }

    /** A fluffy snow beast: one big round body, a head forward with pale eyes in a dark blue face, short arms in mitts. */
    private static Being yeti(BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double low = 1 - 0.18 * cast;
        double sway = 0.06 * step;
        double bob = 0.05 * Math.abs(step);
        Color fur = new Color(206, 236, 255);
        Color tuft = new Color(214, 240, 255);
        Color face = new Color(52, 80, 126);
        Color eyes = new Color(232, 246, 255);
        Color mitt = new Color(96, 128, 176);
        BeingSketch b = new BeingSketch()
                .ball(0.2 + 0.22 * step, 0.4, 0.14, 0.22, mitt)
                .ball(0.2 - 0.22 * step, -0.4, 0.14, 0.22, mitt)
                .ball(-0.12, sway, (0.82 + bob) * low, 0.8, fur);
        for (int side = -1; side <= 1; side += 2) {
            double swing = -0.2 * step * side * (1 - cast);
            double handX = 0.12 + swing + 0.38 * cast;
            double handY = side * (0.86 - 0.5 * cast) + sway;
            b.ball(-0.22, side * 0.72 + sway, (1.16 + bob) * low, 0.27, tuft)
                    .limb(handX, handY, (0.88 + 0.1 * cast) * low, 0.21, handX + 0.06, handY, (0.48 + 0.1 * cast) * low, 0.27,
                            mitt)
                    .limb(-0.04, side * 0.72 + sway, (1.04 + bob) * low, 0.25, handX, handY, (0.9 + 0.1 * cast) * low, 0.22, fur);
        }
        double hx = 0.42;
        double hz = (1.38 + bob) * low;
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(hx - 0.36, sway * 1.2, hz + 0.42, 0.18, tuft).ball(hx - 0.1, sway * 1.2 + 0.3, hz + 0.4, 0.15, tuft)
                    .ball(hx - 0.1, sway * 1.2 - 0.3, hz + 0.4, 0.15, tuft);
        }
        if (pose.atLeast(RankLook.ELITE)) {
            Color horn = pose.atLeast(RankLook.CHAMPION) ? GOLD : new Color(240, 232, 210);
            for (int side = -1; side <= 1; side += 2) {
                double y = side * 0.62 + sway;
                b.limb(hx - 0.1, side * 0.34 + sway, hz + 0.3, 0.13, hx - 0.18, y, hz + 0.5, 0.09, horn)
                        .limb(hx - 0.18, y, hz + 0.5, 0.09, hx - 0.06, y + side * 0.06, hz + 0.8, 0.04, horn);
            }
        }
        b.head(hx, sway * 1.2, hz, 0.55, fur, Face.hooded(face, 0.62, Face.Eyes.glowing(0.1, 0.38, 0.48, eyes)))
                .ball(hx - 0.14, sway * 1.2, hz + 0.5, 0.2, tuft);
        if (cast > 0) {
            b.halo(0, 0, 0.9, 0.9 + 0.8 * cast, fur, 0.45 * cast);
        }
        b.shadow(1.0);
        return b.sinking(pose.death());
    }

    /** A creature of cooled lava: one big dark-red stone round a glowing core that swells with its stride, ember eyes. */
    private static Being magma(BeingPose pose) {
        double step = pose.step();
        double gone = pose.death();
        double cast = pose.cast();
        double pulse = 0.5 + 0.5 * Math.cos(2 * Math.PI * pose.gait());
        double rock = 0.03 * step;
        Color body = new Color(104, 36, 34);
        Color head = new Color(146, 56, 46);
        Color deep = new Color(84, 30, 30);
        Color crust = new Color(116, 96, 88);
        Color ash = new Color(64, 48, 46);
        Color glow = BeingPainter.mix(new Color(232, 96, 32), new Color(255, 196, 90), 0.6 * pulse + cast);
        double apart = 1 + 0.8 * gone;
        double drop = 1 - 0.55 * gone;
        double coreR = (0.34 + 0.06 * pulse + 0.1 * cast) * (1 - 0.3 * gone);
        BeingSketch b = new BeingSketch();
        if (gone > 0) {
            b.stone(0.4 * apart, 0, 0.76 * drop, coreR, BeingPainter.mix(glow, ash, gone));
        } else {
            b.lamp(0.4, 0, 0.76 + rock, coreR, glow)
                    .halo(0.4, 0, 0.8, 1.0 + 0.3 * pulse + 0.8 * cast, new Color(255, 120, 40), 0.32 + 0.14 * pulse + 0.3 * cast);
        }
        b.stone(0.12 + 0.2 * step * (1 - gone), 0.44 * apart, 0.18 * drop, 0.22, deep)
                .stone(0.12 - 0.2 * step * (1 - gone), -0.44 * apart, 0.18 * drop, 0.22, deep)
                .stone(-0.12 * apart, 0, (0.84 + rock) * drop, 0.8 * (1 - 0.2 * gone), body);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.stone(-0.56 * apart, 0.12, (1.3 + rock) * drop, 0.3, crust);
        }
        if (pose.atLeast(RankLook.ELITE) && gone == 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.limb(-0.3, side * 0.3, 1.4 + rock, 0.16, -0.46, side * 0.42, 1.86 + rock, 0.04, deep);
            }
        }
        if (pose.atLeast(RankLook.CHAMPION) && gone == 0) {
            Color flame = new Color(255, 214, 100);
            b.lamp(-0.42, 0, 1.6 + rock, 0.2, flame)
                    .lamp(-0.46, 0, 1.9 + 0.04 * pulse, 0.14, flame)
                    .lamp(-0.5, 0, 2.14 + 0.08 * pulse, 0.08, new Color(255, 240, 180))
                    .halo(-0.46, 0, 1.86, 0.7, new Color(255, 170, 60), 0.65);
        }
        return b.stone((0.36 - 0.26 * step * (1 - gone)) * apart, 0.96 * apart, 0.5 * drop, 0.32, deep)
                .stone((0.36 + 0.26 * step * (1 - gone)) * apart, -0.96 * apart, 0.5 * drop, 0.32, deep)
                .stoneHead(0.3 * apart, 0, (1.62 + rock) * drop, 0.46, head,
                        Face.bare(Face.Eyes.glowing(0.11, 0.4, 0.45, BeingPainter.mix(new Color(255, 238, 176), ash, gone))))
                .shadow(0.95 + 0.4 * gone)
                .done();
    }
}
