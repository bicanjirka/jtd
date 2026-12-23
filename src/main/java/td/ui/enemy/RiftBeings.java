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
 * The natives of the rift, beings from the other side in its violets and pale lilacs, a little unreal: long swept ears,
 * see-through parts, lights, and the rift's one gold in their eyes. Its members: {@link EnemyLook#MIRAGE},
 * {@link EnemyLook#MIRROR_IMAGE}, {@link EnemyLook#HERALD}, {@link EnemyLook#ECLIPSE}.
 */
final class RiftBeings {

    /** The rift's gold, in every native's eyes, and a Champion's one mark. */
    private static final Color RIFT_GOLD = new Color(255, 212, 104);
    private static final Color LILAC = new Color(226, 214, 255);
    /** The dark of a native's face, which its gold eyes shine out of. */
    private static final Color DEEP = new Color(54, 34, 96);
    private static final Color MIRAGE_BODY = new Color(177, 146, 250);
    private static final Color MIRAGE_DEEP = new Color(136, 107, 208);
    private static final Color MIRAGE_ECHO = new Color(196, 178, 255);
    private static final Color MIRROR = new Color(226, 220, 255);
    private static final Color MIRROR_RUFF = new Color(176, 166, 220);
    /** An echo's eyes: dim, so that no one takes it for the one it follows. */
    private static final Color ECHO_EYE = new Color(222, 212, 250);

    /** How many corners the round rim of the moon has. */
    private static final int RIM_CORNERS = 14;

    private RiftBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.MIRAGE, new WalkingDesign(RiftBeings::mirage, Gait.of(2.4, 0)),
                EnemyLook.MIRROR_IMAGE, new WalkingDesign(RiftBeings::mirrorImage, Gait.of(2.4, 0)),
                EnemyLook.HERALD, new WalkingDesign(RiftBeings::herald, Gait.of(1.8, 0.24).fine()),
                EnemyLook.ECLIPSE, new WalkingDesign(RiftBeings::eclipse, Gait.of(2.4, 0)));
    }

    private static Face riftFace(BeingPose pose, double size, double dark) {
        return Face.hooded(DEEP, dark, Face.Eyes.glowing(size, 0.52, 0.62, RIFT_GOLD).narrowed(pose.atLeast(RankLook.VETERAN)));
    }

    /**
     * A round-headed sprite with two long ears, floating, a see-through echo of it close behind. Its rank grows its echoes: a pale
     * ruff to either side of it, a wider one and narrowed eyes, then a trail of them that tapers behind it, longer on a Champion, its
     * ears tipped in gold. It fades with them.
     */
    private static Being mirage(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        b.seated(0, 0, 0.6, on -> {
            trail(on, pose, gone);
            if (gone > 0) {
                echo(on, pose, new double[] {0.36, 0, 0.6 + 0.5 * gone, 1, 1}, MIRAGE_BODY, 1 - gone, true);
            } else {
                sprite(on, pose, 0.36, 0.6);
            }
        });
        return b.shadow(0.3 * (1 - gone)).done();
    }

    /** What follows a Mirage: where it was a moment before, on the highest ranks a moment before that too, each smaller and fainter. */
    private static void trail(BeingSketch b, BeingPose pose, double gone) {
        double apart = 1 + 0.6 * gone;
        double left = 1 - gone;
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.sheer(-0.96 * apart, 0, 0.96, 0.19, MIRAGE_ECHO, 0.24 * left);
        }
        if (pose.atLeast(RankLook.ELITE)) {
            b.sheer(-0.82 * apart, 0, 0.86, 0.32, MIRAGE_ECHO, 0.32 * left);
        }
        echo(b, pose, new double[] {pose.ranked(-0.6, -0.6, -0.6, -0.42, -0.42) * apart, 0, 0.7, 0.86, 1}, MIRAGE_ECHO, 0.48 * left, false);
    }

    /**
     * The copy a Mirage leaves: its shape alone, pale and see-through, without the rift's gold at any rank. It has the Mirage's ruff,
     * then longer ears, on a Champion a faint echo behind it; it shatters.
     */
    private static Being mirrorImage(BeingPose pose) {
        double gone = pose.death();
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        if (gone > 0) {
            double out = 1 + 1.4 * gone;
            double left = 1 - 0.6 * gone;
            double[][] shards = {{0.35, 0.25, 0.8}, {0.1, -0.35, 0.9}, {-0.3, 0.3, 0.5}, {-0.35, -0.2, 0.7}, {0.4, -0.15, 0.4}};
            for (double[] s : shards) {
                double x = s[0] * out;
                double y = s[1] * out;
                double z = s[2] * left;
                b.facet(MIRROR, true, x, y, z - 1, List.of(new double[] {x + 0.26 * left, y, z}, new double[] {x - 0.1, y + 0.2 * left, z},
                        new double[] {x - 0.2 * left, y - 0.18 * left, z}));
            }
            return b.shadow(0.4 * (1 - gone)).done();
        }
        b.seated(0, 0, 0.6, on -> {
            if (pose.atLeast(RankLook.CHAMPION)) {
                on.sheer(-0.64, 0, 0.82, 0.36, MIRROR, 0.4);
            }
            ruff(on, pose, new double[] {0.02, 0.52, 1}, MIRROR_RUFF);
            echo(on, pose, new double[] {0.2, 0, 0.55, 1.1, pose.ranked(1, 1, 1, 1.6, 1.9)}, MIRROR, 0.86, !pose.atLeast(RankLook.CHAMPION));
            AffixLooks.onBack(on, pose, new double[] {-0.1, 0, 1.12}, 0.35, 0.24, 0.32);
            AffixLooks.onHead(on, pose, 0.2, 0, 0.7, 0.5);
        });
        return b.shadow(0.4).done();
    }

    /** The Mirage itself, its head {@code x} ahead and {@code z} up, all of it solid, gold eyes in the dark of its face. */
    private static void sprite(BeingSketch b, BeingPose pose, double x, double z) {
        double sway = 0.1 * Math.sin(pose.phase(1));
        b.bend(new double[] {x - 0.08, 0, z - 0.12, 0.42}, new double[] {x - 0.5, 0.4 * sway, z - 0.34, 0.24},
                new double[] {x - 0.92, sway, z - 0.2, 0.03}, MIRAGE_DEEP, 0, MIRAGE_DEEP);
        ruff(b, pose, new double[] {x - 0.14, z - 0.06, 1}, LILAC);
        for (int side = -1; side <= 1; side += 2) {
            ear(b, pose, new double[] {x - 0.1, side * 0.26, z + 0.34}, side, sway);
        }
        AffixLooks.onShoulders(b, pose, new double[] {x - 0.14, 0, z + 0.2}, 0.58, 0.24, 0.2);
        b.head(x, 0, z + 0.06, 0.56, MIRAGE_BODY, riftFace(pose, 0.12, 0.84));
        AffixLooks.onHead(b, pose, x - 0.02, 0, z + 0.14, 0.48);
    }

    /** A ruff to either side of a neck {@code at} (ahead, up, how large), from the second rank on. */
    private static void ruff(BeingSketch b, BeingPose pose, double[] at, Color pale) {
        if (pose.atLeast(RankLook.SOLDIER)) {
            double out = pose.ranked(0, 0.46, 0.62, 0.62, 0.62) * at[2];
            double thick = pose.ranked(0, 0.22, 0.27, 0.27, 0.27) * at[2];
            b.limb(at[0], -out, at[1], thick, at[0], out, at[1], thick, pale);
        }
    }

    /** A Mirage's ear, long and laid back, a Champion's tipped in gold. */
    private static void ear(BeingSketch b, BeingPose pose, double[] root, double side, double sway) {
        double[] from = {root[0], root[1], root[2], 0.17};
        b.bend(from, new double[] {root[0] - 0.4, root[1] + side * 0.16, root[2] + 0.5, 0.19},
                new double[] {root[0] - 0.84, root[1] + side * (0.2 + sway), root[2] + 0.56, 0.04}, MIRAGE_BODY,
                pose.atLeast(RankLook.CHAMPION) ? 0.3 : 0, RIFT_GOLD);
    }

    /**
     * A sprite's shape seen through, round {@code at} ({@code x, y, z}, its size, how long its ears are), {@code alpha} opaque, with a tail
     * if {@code tailed}: as few masses as show it, none over another, since each shows through the next.
     */
    private static void echo(BeingSketch b, BeingPose pose, double[] at, Color tone, double alpha, boolean tailed) {
        double sway = 0.1 * Math.sin(pose.phase(1) - 1);
        double x = at[0];
        double y = at[1];
        double z = at[2];
        double s = at[3];
        double ear = at[4];
        for (int side = -1; side <= 1; side += 2) {
            b.sheerLimb(x - 0.3 * s, y + side * 0.4 * s, z + 0.62 * s, 0.13 * s, x - (0.3 + 0.32 * ear) * s, y + side * (0.4 + 0.08 * ear + sway) * s,
                    z + (0.62 + 0.18 * ear) * s, 0.06 * s, tone, alpha);
        }
        if (tailed) {
            b.sheerLimb(x - 0.44 * s, y, z - 0.08 * s, 0.22 * s, x - 0.86 * s, y + sway * s, z - 0.1 * s, 0.03, tone, alpha);
        }
        b.sheerHead(x, y, z + 0.06 * s, 0.56 * s, tone, alpha, Face.bare(Face.Eyes.glowing(0.12 * s, 0.5, 0.5, tone == MIRROR ? Color.WHITE : ECHO_EYE)
                .narrowed(pose.atLeast(RankLook.VETERAN))));
    }

    /**
     * A little runner leaning into a long stride: a violet tabard, a cap over a pale face swept back to a violet point, and two lilac
     * streamers flying from it. Its rank grows its colours: a pale mantle, a broader one and narrowed eyes, then longer
     * streamers that drape to either side, gold at their ends on a Champion.
     */
    private static Being herald(BeingPose pose) {
        double bob = 0.06 * Math.abs(pose.step());
        double flutter = 0.12 * Math.sin(pose.phase(2));
        Color cap = new Color(250, 194, 66);
        Color tabard = new Color(140, 98, 206);
        Color boot = new Color(104, 70, 164);
        Color face = new Color(255, 240, 204);
        double hz = 1.3 + bob;
        BeingSketch b = BeingSketch.smooth();
        b.seated(0, 0, 0.8, on -> {
            for (int side = -1; side <= 1; side += 2) {
                BeingPose.Foot foot = pose.foot(side > 0 ? 0 : 0.5);
                on.ball(foot.ahead(), side * 0.3, 0.22 + foot.up(), 0.24, boot);
            }
            on.limb(-0.1, 0, 0.5 + bob, 0.52, 0.06, 0, 1.0 + bob, 0.42, tabard);
            ruff(on, pose, new double[] {0.02, 0.86 + bob, 1}, LILAC);
            AffixLooks.onShoulders(on, pose, new double[] {-0.06, 0, 1.14 + bob}, 0.6, 0.22, 0.2);
            on.head(0.2, 0, hz, 0.54, cap, Face.hooded(face, 0.76,
                    Face.Eyes.dark(0.17, 0.46, 0.36, new Color(60, 34, 100)).narrowed(pose.atLeast(RankLook.VETERAN))));
            for (int side = -1; side <= 1; side += 2) {
                streamer(on, pose, side, hz, flutter);
            }
            on.bend(new double[] {0.04, 0, hz + 0.2, 0.42}, new double[] {-0.44, 0, hz + 0.5, 0.27},
                    new double[] {-0.92, 0, hz + 0.38, 0.06}, cap, pose.ranked(0.45, 0.45, 0.45, 0.28, 0.28), tabard);
            AffixLooks.onHead(on, pose, 0.18, 0, hz + 0.1, 0.48);
        });
        return b.shadow(0.66).sinking(pose.death());
    }

    /** One of the two streamers forked from the point of the Herald's cap; long ones that drape to either side on the highest ranks. */
    private static void streamer(BeingSketch b, BeingPose pose, double side, double z, double flutter) {
        double[] root = {-0.72, side * 0.06, z + 0.32, 0.1};
        if (!pose.atLeast(RankLook.ELITE)) {
            b.bend(root, new double[] {-0.94, side * 0.3 + 0.5 * flutter, z + 0.1, 0.13}, new double[] {-1.14, side * 0.5 + flutter, z - 0.34, 0.05}, LILAC, 0, LILAC);
            return;
        }
        double full = pose.ranked(0, 0, 0, 0.7, 1);
        b.bend(root, new double[] {-0.86, side * (0.36 + 0.24 * full) + 0.5 * flutter, z + 0.02 - 0.08 * full, 0.16},
                new double[] {-0.96, side * (0.42 + 0.46 * full) + flutter, z - 0.36 - 0.34 * full, 0.05}, LILAC,
                pose.atLeast(RankLook.CHAMPION) ? 0.28 : 0, RIFT_GOLD);
    }

    /**
     * A small moon spirit riding in a violet crescent whose horns point the way it goes. Its rank grows the moon: a pale rim
     * round its back, a wider one and narrowed eyes, then its horns grow long, gold at their points on a Champion. As it casts the
     * crescent fills to a dark full moon in a pale ring; it dies as the moon wanes to nothing.
     */
    private static Being eclipse(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        double wave = Math.sin(pose.phase(1));
        Color moon = BeingPainter.mix(new Color(141, 104, 203), new Color(46, 30, 84), cast);
        double z = 0.72;
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        b.seated(0, 0, z, on -> {
            if (cast > 0) {
                on.lamp(0, 0, z, 0.55 + 0.56 * cast, LILAC).ball(0, 0, z, 0.95 * cast, moon);
            }
            crescent(on, pose, z, moon);
            AffixLooks.onBack(on, pose, new double[] {-0.5, 0, z + 0.3}, 0.5, 0.24, 0.4);
            rider(on, pose, 0.05 * wave + z + 0.6 * gone, 1 - gone);
        });
        return b.shadow(0.32 * (1 - 0.6 * gone)).done();
    }

    /**
     * The crescent, two halves that meet at its back and taper to its horns, which reach on past the rider on the highest
     * ranks; from the second rank on in a pale rim. It thins away as it wanes.
     */
    private static void crescent(BeingSketch b, BeingPose pose, double z, Color moon) {
        double left = 1 - pose.death();
        double rim = pose.ranked(0, 0.12, 0.18, 0.18, 0.18) * left;
        double reach = pose.ranked(0, 0, 0, 0.34, 0.54);
        if (rim > 0) {
            List<double[]> edge = new ArrayList<>(2 * RIM_CORNERS);
            for (int i = 0; i < 2 * RIM_CORNERS; i++) {
                boolean outer = i < RIM_CORNERS;
                double a = Math.PI * (0.32 + 1.36 * (outer ? i : 2 * RIM_CORNERS - 1 - i) / (RIM_CORNERS - 1));
                double r = (outer ? 0.98 : 0.98 - 0.4 * Math.sin((a / Math.PI - 0.32) * Math.PI / 1.36)) * left;
                edge.add(new double[] {r * Math.cos(a) + 0.06 - rim, r * Math.sin(a), z});
            }
            b.facet(LILAC, true, 0, 0, 0, edge);
        }
        for (int side = -1; side <= 1; side += 2) {
            b.bend(new double[] {-0.56, 0, z, 0.34 * left}, new double[] {-0.22 + 0.3 * reach, side * (0.74 + 0.16 * reach), z, (0.25 + 0.04 * reach) * left},
                    new double[] {0.66 + reach, side * (0.62 - 0.12 * reach), z + 0.9 * reach, 0.02}, moon, pose.atLeast(RankLook.CHAMPION) ? 0.3 : 0, RIFT_GOLD);
        }
    }

    /** The moon's rider at height {@code z}, {@code shown} of it: a round lilac head with two small ears over a small body. */
    private static void rider(BeingSketch b, BeingPose pose, double z, double shown) {
        Color lilac = new Color(214, 198, 255);
        double x = 0.24;
        double hz = z + 0.42;
        if (shown < 1) {
            b.sheerHead(x, 0, hz, 0.42, lilac, shown, riftFace(pose, 0.1, 0.86));
            return;
        }
        b.ball(x - 0.04, 0, z, 0.32, MIRAGE_DEEP);
        for (int side = -1; side <= 1; side += 2) {
            b.flow(x - 0.04, side * 0.22, hz + 0.2, 0.13, x - 0.2, side * 0.4, hz + 0.62, 0.05, lilac);
        }
        b.head(x, 0, hz, 0.42, lilac, riftFace(pose, 0.1, 0.86));
        AffixLooks.onHead(b, pose, x - 0.02, 0, hz + 0.06, 0.36);
    }
}
