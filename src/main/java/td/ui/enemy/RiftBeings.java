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
 * The natives of the rift, beings from the other side in its violets and pale lilacs, a little unreal: long swept ears,
 * see-through parts, lights, and the rift's one gold in their eyes. Its members: {@link EnemyLook#MIRAGE},
 * {@link EnemyLook#MIRROR_IMAGE}, {@link EnemyLook#HERALD}, {@link EnemyLook#ECLIPSE}, {@link EnemyLook#MONOLITH}.
 */
final class RiftBeings {

    /** The rift's gold, in every native's eyes. */
    private static final Color RIFT_GOLD = new Color(255, 212, 104);
    private static final Color LILAC = new Color(226, 214, 255);
    private static final Color DEEP = new Color(62, 40, 104);
    private static final Color MIRAGE_BODY = new Color(185, 155, 255);
    private static final Color MIRAGE_HEAD = new Color(204, 182, 255);
    private static final Color MIRROR = new Color(220, 210, 255);
    private static final double TWIN_ALPHA = 0.5;

    private RiftBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(
                EnemyLook.MIRAGE, RiftBeings::mirage,
                EnemyLook.MIRROR_IMAGE, RiftBeings::mirrorImage,
                EnemyLook.HERALD, RiftBeings::herald,
                EnemyLook.ECLIPSE, RiftBeings::eclipse,
                EnemyLook.MONOLITH, RiftBeings::monolith);
    }

    private static Face riftFace(double size, double spread, double lift) {
        return Face.bare(Face.Eyes.glowing(size, spread, lift, RIFT_GOLD));
    }

    /** A small round sprite with soft swept ears and a wisp for feet, its see-through twin half a step behind. */
    private static Being mirage(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = new BeingSketch().hover(0.2 * (1 - gone));
        figure(b, pose, new double[] {-0.62, 0.22}, pose.gait() - 1.0 / 6, MIRAGE_BODY, TWIN_ALPHA * (1 - gone), gone);
        figure(b, pose, new double[] {0.3, -0.1}, pose.gait(), MIRAGE_BODY, gone > 0 ? 0.9 * (1 - gone) : 1, gone);
        return b.shadow(0.85).done();
    }

    /** The copy a Mirage leaves: its figure alone, pale and see-through, without the rift's gold; it shatters. */
    private static Being mirrorImage(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = new BeingSketch().hover(0.2);
        if (gone > 0) {
            double[][] shards = {{0.2, 0.15, 1.3, 0.34}, {-0.2, -0.15, 1.2, 0.3}, {0.1, -0.3, 0.6, 0.24}, {-0.15, 0.3, 0.5, 0.22},
                {0.05, 0, 1.9, 0.18}, {-0.5, 0.05, 0.4, 0.18}};
            for (double[] s : shards) {
                double out = 1 + 1.4 * gone;
                b.sheer(s[0] * out, s[1] * out, s[2] * (1 - 0.6 * gone), s[3] * (1 - 0.5 * gone), MIRROR, 0.6 * (1 - gone));
            }
            return b.shadow(0.6 * (1 - gone)).done();
        }
        figure(b, pose, new double[] {0.1, 0}, pose.gait(), MIRROR, 0.6, 0);
        return b.shadow(0.6).done();
    }

    /**
     * One rift sprite round {@code at}, floating: a round head with two soft ears swept back, a small body tapering to
     * a wisp. Opaque, it has the rift's gold eyes; see-through, pale ones.
     */
    private static void figure(BeingSketch b, BeingPose pose, double[] at, double gait, Color tone, double alpha, double gone) {
        double wave = Math.sin(2 * Math.PI * gait);
        double x = at[0];
        double y = at[1];
        double bob = 0.07 * wave + 0.4 * gone;
        double sway = 0.05 * wave;
        boolean solid = alpha >= 1;
        Color head = tone == MIRAGE_BODY ? MIRAGE_HEAD : tone;
        Face face = solid ? riftFace(0.12, 0.42, 0.12) : Face.bare(Face.Eyes.glowing(0.11, 0.42, 0.12, Color.WHITE));
        double drift = 0.4 * gone;
        mass(b, solid, new double[] {x - 0.46 - drift, y - sway * 2, 0.1 + bob * 0.5, 0.06}, new double[] {x - 0.06, y, 0.5 + bob, 0.32},
                tone, alpha);
        mass(b, solid, new double[] {x - 0.04, y, 0.5 + bob, 0.36}, new double[] {x, y + sway, 0.8 + bob, 0.34}, tone, alpha);
        if (pose.atLeast(RankLook.VETERAN)) {
            Color trim = pose.atLeast(RankLook.CHAMPION) && solid ? RIFT_GOLD : LILAC;
            mass(b, solid, new double[] {x + 0.04, y - 0.32, 0.92 + bob, 0.09}, new double[] {x + 0.04, y + 0.32, 0.92 + bob, 0.09}, trim,
                    alpha);
        }
        double hx = x + 0.08;
        double hy = y + sway;
        double hz = 1.3 + bob + drift;
        for (int side = -1; side <= 1; side += 2) {
            double flick = 0.05 * side * wave;
            mass(b, solid, new double[] {hx - 0.1, hy + side * 0.28, hz + 0.24, 0.17},
                    new double[] {hx - 0.42, hy + side * (0.46 + flick), hz + 0.6, 0.08}, head, alpha);
        }
        if (solid) {
            b.head(hx, hy, hz, 0.52, head, face);
        } else {
            b.sheerHead(hx, hy, hz, 0.52, head, alpha, face);
        }
        if (pose.atLeast(RankLook.ELITE)) {
            b.sheerLimb(hx - 0.36, hy, hz + 0.4, 0.12, hx - 0.95, hy - sway, hz + 0.25, 0.03, LILAC, Math.min(alpha, 0.8));
        }
        if (pose.atLeast(RankLook.CHAMPION) && solid) {
            b.lamp(hx, hy, hz + 0.95, 0.09, RIFT_GOLD).halo(hx, hy, hz + 0.95, 0.45, RIFT_GOLD, 0.5);
        }
    }

    /** A swept mass, solid or see-through: each end {@code x, y, z, r}. */
    private static void mass(BeingSketch b, boolean solid, double[] from, double[] to, Color color, double alpha) {
        if (solid) {
            b.limb(from[0], from[1], from[2], from[3], to[0], to[1], to[2], to[3], color);
        } else {
            b.sheerLimb(from[0], from[1], from[2], from[3], to[0], to[1], to[2], to[3], color, alpha);
        }
    }

    /**
     * A little runner leaning hard into a long stride: a violet tabard, a gold cap over a pale face, and the cap's long
     * gold point swept straight back with a lilac streamer under it.
     */
    private static Being herald(BeingPose pose) {
        double step = pose.step();
        double bob = 0.08 * Math.abs(step);
        double flutter = Math.sin(4 * Math.PI * pose.gait());
        Color gold = new Color(252, 206, 78);
        Color tabard = new Color(132, 92, 196);
        Color glove = new Color(236, 178, 58);
        Color face = new Color(255, 240, 204);
        Color eyes = new Color(60, 34, 100);
        BeingSketch b = new BeingSketch()
                .ball(0.3 + 0.46 * step, 0.28, 0.16 + 0.16 * Math.max(0, step), 0.2, DEEP)
                .ball(0.3 - 0.46 * step, -0.28, 0.16 + 0.16 * Math.max(0, -step), 0.2, DEEP)
                .ball(0.14 - 0.3 * step, 0.56, 0.86 + bob, 0.14, glove)
                .ball(0.14 + 0.3 * step, -0.56, 0.86 + bob, 0.14, glove)
                .limb(-0.04, 0, 0.42 + bob, 0.62, 0.14, 0, 1.06 + bob, 0.42, tabard);
        if (pose.atLeast(RankLook.VETERAN)) {
            b.limb(0.14, -0.36, 1.12 + bob, 0.11, 0.14, 0.36, 1.12 + bob, 0.11, gold);
        }
        double hx = 0.24;
        double hz = 1.5 + bob;
        b.limb(hx - 0.3, 0, hz + 0.08, 0.13, hx - 1.05, 0.05 * flutter, hz - 0.3 + 0.12 * flutter, 0.03, LILAC);
        if (pose.atLeast(RankLook.ELITE)) {
            b.limb(hx - 0.3, 0, hz - 0.12, 0.11, hx - 0.9, -0.05 * flutter, hz - 0.6 - 0.12 * flutter, 0.03, LILAC);
        }
        b.limb(hx - 0.22, 0, hz + 0.36, 0.34, hx - 1.45, 0, hz + 0.2, 0.05, gold)
                .head(hx, 0, hz, 0.56, gold, Face.hooded(face, 0.5, Face.Eyes.dark(0.13, 0.4, 0.3, eyes)));
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.lamp(hx + 0.3, 0, hz + 0.5, 0.1, LILAC).halo(hx + 0.3, 0, hz + 0.5, 0.45, LILAC, 0.5);
        }
        return b.shadow(0.8).sinking(pose.death());
    }

    /**
     * A small moon spirit floating in a violet crescent; its veil winds up as the crescent fills to a dark full moon
     * in a pale ring of light, and it dies as the moon wanes to nothing.
     */
    private static Being eclipse(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        double wave = Math.sin(2 * Math.PI * pose.gait());
        Color moon = BeingPainter.mix(new Color(120, 82, 180), new Color(38, 24, 70), cast);
        Color rider = new Color(214, 198, 255);
        double mz = 0.9;
        double bite = 0.72 * (1 - 0.8 * cast) + 0.5 * gone;
        double biteZ = mz + 1.0 * (1 - gone) + 0.3 * cast;
        BeingSketch b = new BeingSketch().hover((0.34 + 0.07 * wave) * (1 - gone))
                .crescent(0, 0, mz, 0.86, 0, 0, biteZ, bite, moon);
        double ry = 0.08 * wave;
        double rz = mz + 0.24;
        double rise = 0.6 * gone;
        for (int side = -1; side <= 1; side += 2) {
            b.limb(-0.06, ry + side * 0.2, rz + 0.18 + rise, 0.12, -0.3, ry + side * 0.34, rz + 0.44 + rise, 0.06, rider);
        }
        if (gone > 0) {
            b.sheerHead(0, ry, rz + rise, 0.36, rider, 1 - gone, riftFace(0.13, 0.5, 0.1));
        } else {
            b.head(0, ry, rz, 0.36, rider, riftFace(0.13, 0.5, 0.1));
        }
        if (pose.atLeast(RankLook.VETERAN)) {
            Color cap = pose.atLeast(RankLook.CHAMPION) ? RIFT_GOLD : LILAC;
            double reach = pose.atLeast(RankLook.ELITE) ? 0.95 : 0.7;
            b.limb(-0.02, ry, rz + 0.3 + rise, 0.13, -0.08, ry, rz + reach + rise, 0.025, cap);
            if (pose.atLeast(RankLook.ELITE)) {
                Color star = pose.atLeast(RankLook.CHAMPION) ? RIFT_GOLD : LILAC;
                b.lamp(-0.08, ry, rz + reach + 0.1 + rise, 0.07, star).halo(-0.08, ry, rz + reach + 0.1 + rise, 0.4, star, 0.5);
            }
        }
        b.halo(0, 0, mz, 1.0 + 1.0 * cast, LILAC, (0.1 + 0.22 * cast) * (1 - gone));
        return b.shadow(0.8 * (1 - 0.6 * gone)).done();
    }

    /**
     * A tall standing stone that walks on two stone feet: two small gold eyes high on it, a violet rune glowing on its
     * face, flaring as it casts; it dies falling apart, the rune going out. Each phase of its fight breaks it further
     * open on the light inside it, violet first and the rift's gold at last.
     */
    private static Being monolith(BeingPose pose) {
        double gone = pose.death();
        double step = pose.step();
        double cast = pose.cast();
        double rock = 0.04 * step;
        Color stone = new Color(118, 115, 152);
        Color dark = new Color(90, 86, 122);
        Color pale = new Color(140, 136, 174);
        Color glow = new Color(175, 120, 255);
        Color rune = BeingPainter.mix(BeingPainter.mix(glow, new Color(240, 226, 255), 0.4 * cast), dark, Math.min(1, gone * 1.6));
        double fade = Math.max(0, 1 - gone * 1.6);
        BeingSketch b = new BeingSketch();
        double[][] stack = {{0, 0.66, 0.66}, {0.02, 1.4, 0.62}, {0.03, 2.15, 0.58}};
        if (gone > 0) {
            for (int i = 0; i < stack.length; i++) {
                double side = i % 2 == 0 ? 1 : -1;
                double tumble = gone * (0.5 + 0.35 * i);
                b.stone(stack[i][0] + tumble, side * tumble * 0.6, Math.max(stack[i][2] * 0.7, stack[i][1] * (1 - gone)),
                        stack[i][2] * (1 - 0.15 * gone), i == 2 ? pale : stone);
            }
            b.stone(0.1, 0.42 + 0.5 * gone, 0.2, 0.28, dark).stone(0.1, -0.42 - 0.5 * gone, 0.2, 0.28, dark);
            double fx = stack[0][2] + 0.5 * gone;
            double fz = Math.max(stack[0][2] * 0.7, stack[0][1] * (1 - gone));
            runeOn(b, rune, fx, 0, fz + 0.2);
            return b.halo(fx, 0, fz + 0.2, 0.9, glow, 0.35 * fade).shadow(1.0 + 0.4 * gone).done();
        }
        if (pose.phase() > 0) {
            return brokenMonolith(b, pose);
        }
        b.stone(0.22 + 0.2 * step, 0.46, 0.22, 0.32, dark)
                .stone(0.22 - 0.2 * step, -0.46, 0.22, 0.32, dark)
                .limb(0, rock, 0.62, 0.7, 0.03, rock * 3, 2.5, 0.58, stone)
                .stoneHead(0.03, rock * 3, 2.55, 0.58, stone, riftFace(0.09, 0.38, 0.12));
        runeOn(b, rune, 0.62, rock * 2, 1.45);
        return b.halo(0.62, rock * 2, 1.45, 0.9 + 0.9 * cast, glow, 0.35 + 0.35 * cast).shadow(0.95).done();
    }

    /** The Monolith broken open: its three stones held apart by the light between them. */
    private static Being brokenMonolith(BeingSketch b, BeingPose pose) {
        double step = pose.step();
        double cast = pose.cast();
        double rock = 0.05 * step;
        boolean ablaze = pose.phase() > 1;
        Color stone = ablaze ? new Color(70, 64, 100) : new Color(98, 94, 134);
        Color dark = ablaze ? new Color(52, 46, 78) : new Color(74, 70, 106);
        Color violet = new Color(175, 120, 255);
        Color core = ablaze ? RIFT_GOLD : new Color(200, 160, 255);
        Color rune = BeingPainter.mix(core, Color.WHITE, 0.25 + 0.4 * cast);
        double gap = ablaze ? 0.3 : 0.24;
        double drift = 0.05 * Math.sin(2 * Math.PI * pose.gait() + 1);
        double middle = 1.68 + gap;
        double top = middle + 1.02 + gap + drift;
        b.stone(0.22 + 0.2 * step, 0.46, 0.22, 0.32, dark)
                .stone(0.22 - 0.2 * step, -0.46, 0.22, 0.32, dark)
                .flow(0, rock, 0.9, 0.42, 0.03, rock * 3, top - 0.2, 0.34, core)
                .limb(0, rock, 0.52, 0.68, 0.01, rock * 1.2, 0.72, 0.64, stone)
                .stone(0.02, rock * 2, middle, 0.56, stone)
                .stone(-0.06, 0.3 + rock * 2, middle + 0.06, 0.42, stone)
                .stone(-0.06, -0.3 + rock * 2, middle + 0.06, 0.42, stone)
                .stoneHead(0.03, rock * 3, top + 0.2, 0.54, stone, riftFace(ablaze ? 0.17 : 0.13, 0.38, 0.12));
        if (ablaze) {
            b.shard(-0.1, 0.32 + rock * 3, top + 0.55, 0.62, 0.16, 0.35, 1.9, dark, 1)
                    .shard(-0.1, -0.32 + rock * 3, top + 0.55, 0.62, 0.16, 0.35, -1.9, dark, 1);
        }
        runeOn(b, rune, 0.56, rock * 2, middle);
        double light = (ablaze ? 0.55 : 0.4) + 0.3 * cast;
        return b.halo(0.1, rock, middle - 0.62, 0.8, core, 0.5 * light)
                .halo(0.1, rock * 3, top - 0.42, 0.7, core, 0.5 * light)
                .halo(0.56, rock * 2, middle, 1.0 + 0.9 * cast, violet, 0.5 * light).shadow(0.95).done();
    }

    /** The Monolith's rune, a stem with two branches, on a face tilted up toward the eye round ({@code x, y, z}). */
    private static void runeOn(BeingSketch b, Color rune, double x, double y, double z) {
        double[] facing = {0.6, 0, 0.8};
        b.mark(rune, 0.1, facing, x - 0.04, y, z + 0.45, x + 0.04, y, z - 0.4)
                .mark(rune, 0.08, facing, x - 0.04, y - 0.26, z + 0.3, x, y, z + 0.1, x - 0.04, y + 0.26, z + 0.3)
                .mark(rune, 0.08, facing, x, y - 0.2, z - 0.15, x + 0.02, y, z - 0.3, x, y + 0.2, z - 0.15);
    }
}
