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
import java.util.stream.Stream;

/**
 * The natives of the storm: weather spirits of soft cloud in greys and blues, with rain blue and lightning yellow as the
 * one bright accent, all floating over their shadows and drifting rather than stepping. Its members:
 * {@link EnemyLook#RAINCLOUD}, {@link EnemyLook#RAINDROP}, {@link EnemyLook#GALE}, {@link EnemyLook#THUNDER},
 * {@link EnemyLook#LIGHTNING}.
 */
final class StormBeings {

    private static final double TAU = 2 * Math.PI;
    /** The storm's one bright accent: the quick twin's body, the slow twin's bolt and eyes. */
    private static final Color BOLT = new Color(255, 225, 80);
    private static final Color RAIN = new Color(95, 150, 240);
    private static final Color STORM_EYE = new Color(26, 34, 66);
    /** A Champion's one mark. */
    private static final Color GOLD = new Color(255, 206, 74);
    /** The slow twin's dark thunderhead, its darker base and brow, and its anvil, which its light shows pale on top. */
    private static final Color THUNDERHEAD = new Color(58, 64, 104);
    private static final Color THUNDERHEAD_BASE = new Color(40, 44, 76);
    private static final Color BROW = new Color(30, 32, 58);
    private static final Color ANVIL = new Color(136, 148, 198);

    /** A bolt's sign: each corner's place across it and along it from its broad end. Begun at its point, so that its first three corners and its last three both turn as the whole does. */
    private static final double[][] SIGN = {{-0.15, 1}, {0.33, 0.4}, {0.03, 0.4}, {0.21, 0}, {0.11, 0}, {-0.33, 0.56}, {-0.03, 0.56}};

    private StormBeings() {
    }

    static Map<EnemyLook, WalkingDesign> designs() {
        return Map.of(
                EnemyLook.RAINCLOUD, new WalkingDesign(StormBeings::raincloud, Gait.of(2.4, 0)),
                EnemyLook.RAINDROP, new WalkingDesign(StormBeings::raindrop, Gait.of(2.4, 0)),
                EnemyLook.GALE, new WalkingDesign(StormBeings::gale, Gait.of(2.4, 0).fine()),
                EnemyLook.THUNDER, new WalkingDesign(StormBeings::thunder, Gait.of(2.4, 0)),
                EnemyLook.LIGHTNING, new WalkingDesign(StormBeings::lightning, Gait.of(2.4, 0)));
    }

    /** A swell from -1 to 1 that goes round once a stride, {@code phase} of a stride later than another. */
    private static double swell(BeingPose pose, double phase) {
        return Math.sin(TAU * (pose.gait() + phase));
    }

    /**
     * A small sleepy cloud: a wide shaded base, puffs heaped behind and over a pale round face, blue rain falling under it. Its rank
     * heaps its cloud: a pale bank to either side of it, a wider one and narrowed eyes, then a tower of puffs, a bolt
     * out of the back of a Champion, gold at its end. It rains itself out.
     */
    private static Being raincloud(BeingPose pose) {
        double gone = pose.death();
        double s = 1 - 0.5 * gone;
        Color grey = new Color(172, 186, 212);
        Color pale = new Color(224, 233, 248);
        Color belly = new Color(122, 136, 170);
        double z = 0.74;
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        rain(b, pose, new double[] {0.28, 0.36 * s}, new double[] {0.06, 0.1 + pose.hover()});
        // Seated over all of its rain, which never falls before its face.
        b.seated(0, 0, 1.4, on -> {
            double bank = pose.ranked(0, 0.56, 0.72, 0.72, 0.72) * s;
            on.limb(-0.06 * s, -0.46 * s, z - 0.04, 0.37 * s, -0.06 * s, 0.46 * s, z - 0.04, 0.37 * s, belly);
            if (pose.atLeast(RankLook.CHAMPION)) {
                // Out of its back, lying in its own plane: under no badge, and never beneath the cloud.
                on.facet(GOLD, true, 0, 0, -1, Stream.of(SIGN).map(corner -> new double[] {-(0.62 + 0.74 * corner[1]) * s, 1.3 * corner[0] * s, z - 0.06}).toList());
            }
            if (pose.atLeast(RankLook.SOLDIER)) {
                double thick = pose.ranked(0, 0.34, 0.38, 0.38, 0.38) * s;
                on.limb(-0.14 * s, -bank, z + 0.24, thick, -0.14 * s, bank, z + 0.24, thick, pale);
            }
            on.ball(-0.46 * s, 0, z + 0.06, 0.48 * s * (1 + 0.05 * swell(pose, 0.1)), grey);
            for (int side = -1; side <= 1; side += 2) {
                on.ball(-0.24 * s, side * 0.42 * s, z + 0.2, 0.38 * s * (1 + 0.06 * swell(pose, 0.35 + 0.15 * side)), grey);
            }
            on.head(0.14 * s, 0, z, 0.6 * s, grey,
                    Face.hooded(pale, 0.8, Face.Eyes.dark(0.18 * s, 0.56, 0.5, STORM_EYE).narrowed(pose.atLeast(RankLook.VETERAN))));
            tower(on, pose, s, z, new Color[] {grey, pale});
            double crown = pose.ranked(0.86, 0.86, 0.86, 1.4, 1.6) * s;
            AffixLooks.onBack(on, pose, new double[] {-0.44 * s, 0, z + crown}, 0.25, 0.27 * s, 0.34 * s);
            AffixLooks.onHead(on, pose, 0.14 * s, 0, z + 0.06, 0.54 * s);
        });
        return b.shadow(0.3 * s).done();
    }

    /** The cloud's crown: one puff, heaped into a tower that leans back on the highest ranks. */
    private static void tower(BeingSketch b, BeingPose pose, double s, double z, Color[] tones) {
        if (!pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.3 * s, 0, z + 0.46 * s, 0.4 * s * (1 + 0.05 * swell(pose, 0.85)), tones[0]);
            return;
        }
        double top = z + pose.ranked(0, 0, 0, 0.98, 1.18) * s;
        b.ball(-0.4 * s, 0, z + 0.6 * s, 0.46 * s, tones[0]);
        for (int side = -1; side <= 1; side += 2) {
            b.ball(-0.5 * s, side * 0.32 * s, top - 0.24 * s, 0.33 * s * (1 + 0.05 * swell(pose, 0.6 + 0.2 * side)), tones[0]);
        }
        b.ball(-0.42 * s, 0, top, 0.42 * s, tones[1]);
    }

    /**
     * Rain under a cloud, {@code ring} its nearest and its furthest streak from the middle, from {@code fall}'s height down by
     * its depth. As many streaks as leave two whole ones to be seen below the cloud from anywhere, whatever the moment.
     */
    private static void rain(BeingSketch b, BeingPose pose, double[] ring, double[] fall) {
        int streaks = 10;
        for (int i = 0; i < streaks; i++) {
            double a = TAU * i / streaks;
            double out = ring[0] + ring[1] * (0.6 + 0.4 * (i % 2));
            double life = (pose.gait() + i * 0.3) % 1;
            double x = out * Math.cos(a);
            double y = out * Math.sin(a);
            double top = fall[0] - fall[1] * life;
            b.shed(life, streak -> streak.beam(x, y, top, x - 0.05, y, top - 0.42, 0.062, RAIN));
        }
    }

    /**
     * One quick drop: a round blue body, its pale face forward, its tip trailing up behind it. Its rank whips up its water: pale
     * foam to either side of it, more of it and narrowed eyes, then its tip a breaking wave, a gold drop flung off a
     * Champion's. It splashes flat.
     */
    private static Being raindrop(BeingPose pose) {
        double gone = pose.death();
        double sway = 0.12 * swell(pose, 0);
        Color water = new Color(92, 156, 250);
        Color foam = new Color(206, 228, 255);
        double z = 0.5;
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        b.seated(0, 0, z, on -> {
            if (pose.atLeast(RankLook.SOLDIER)) {
                double out = pose.ranked(0, 0.48, 0.62, 0.62, 0.62);
                double thick = pose.ranked(0, 0.23, 0.26, 0.26, 0.26);
                on.limb(-0.18, -out, z + 0.04, thick, -0.18, out, z + 0.04, thick, foam);
            }
            on.head(0.12, 0, z, 0.6, water, Face.hooded(foam, 0.8,
                    Face.Eyes.dark(0.19, 0.5, 0.42, STORM_EYE).narrowed(pose.atLeast(RankLook.VETERAN))));
            tip(on, pose, z, sway, new Color[] {water, foam});
            AffixLooks.onBack(on, pose, new double[] {-0.42, 0, z + 0.42}, 0.6, 0.26, 0.36);
            AffixLooks.onHead(on, pose, 0.1, 0, z + 0.08, 0.52);
        });
        if (gone > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.ball(0.1, side * (0.5 + 0.9 * gone), 0.5 + 0.6 * gone, 0.16 * (1 - gone), water);
            }
            return b.shadow(0.34).sinking(Math.min(1, gone * 1.25));
        }
        return b.shadow(0.34).done();
    }

    /** The drop's tip behind it: a point, on the highest ranks a wave that rears up and curls over forward. */
    private static void tip(BeingSketch b, BeingPose pose, double z, double sway, Color[] tones) {
        if (!pose.atLeast(RankLook.ELITE)) {
            b.bend(new double[] {-0.16, 0, z + 0.14, 0.46}, new double[] {-0.64, 0.5 * sway, z + 0.36, 0.25},
                    new double[] {-1.1, sway, z + 0.66, 0.03}, tones[0], 0, tones[0]);
            return;
        }
        double high = pose.ranked(0, 0, 0, 1.25, 1.75);
        b.bend(new double[] {-0.2, 0, z + 0.2, 0.44}, new double[] {-0.94, 0.5 * sway, z + 0.75 * high, 0.19},
                new double[] {-0.4, sway, z + 1.16 * high, 0.05}, tones[0], 0.4, tones[1]);
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.lamp(-0.06, sway, z + 1.2 * high, 0.15, GOLD);
        }
    }

    /**
     * A little wind spirit: a round pale face that leads, a thread of wind trailing behind it, and three long wisps curling out of
     * it and turning round it, each coming round to where the next stood. Its rank grows its wind: a darker collar of it round the
     * face, a wider one and narrowed eyes, then a lock of it that curls over the brow in a hook, gold at its end on a Champion. The wisps wind tighter
     * and rise round the face as it gathers a gust; they unwind and thin away as it dies.
     */
    private static Being gale(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        Color wind = new Color(120, 208, 196);
        Color pale = new Color(206, 246, 238);
        Color face = new Color(226, 250, 244);
        double turn = TAU * pose.gait() / 3 + 0.9 * cast;
        double wide = (1 - 0.16 * cast) * (1 + 0.9 * gone);
        double thin = 1 - 0.8 * gone;
        double z = 0.55 + 0.1 * cast;
        BeingSketch b = BeingSketch.smooth().hover(pose.hover());
        b.seated(0, 0, z, on -> {
            on.bend(new double[] {-0.1, 0, z, 0.2 * thin}, new double[] {-0.72, 0.1 * swell(pose, 0.1), z + 0.1, 0.14 * thin},
                    new double[] {-1.08, 0.18 * swell(pose, 0), z + 0.46, 0.02}, wind, 0, wind);
            for (int k = 0; k < 3; k++) {
                double a = turn + k * TAU / 3;
                on.bend(wisp(a, 0.3 * wide, z - 0.06, 0.24 * thin), wisp(a + 0.8, 0.82 * wide, z + 0.14 + 0.2 * cast, 0.19 * thin),
                        wisp(a + 1.6, 1.12 * wide, z + 0.32 + 0.4 * cast, 0.03 * thin), pale, 0, pale);
            }
            if (pose.atLeast(RankLook.SOLDIER)) {
                on.ball(0.1, 0, z + 0.04, pose.ranked(0, 0.54, 0.62, 0.62, 0.62) * (1 - 0.6 * gone), wind);
            }
            on.head(0.2, 0, z + 0.12, 0.48 * (1 - 0.3 * gone), face,
                    Face.bare(Face.Eyes.dark(0.14, 0.5, 0.42, new Color(20, 66, 70)).narrowed(pose.atLeast(RankLook.VETERAN))));
            lock(on, pose, z, wind);
            AffixLooks.onShoulders(on, pose, new double[] {-0.06, 0, z + 0.24}, 0.5, 0.26, 0.2);
            AffixLooks.onHead(on, pose, 0.18, 0, z + 0.18, 0.43);
        });
        if (cast > 0) {
            b.halo(0, 0, z + 0.4, 0.9 + 0.5 * cast, wind, 0.4 * cast);
        }
        return b.shadow(0.4 * (1 - 0.5 * gone)).done();
    }

    /** The wind spirit's lock of wind off its brow: a wisp lying back, on the highest ranks one that rises and curls over. */
    private static void lock(BeingSketch b, BeingPose pose, double z, Color wind) {
        double shrunk = 1 - 0.7 * pose.death();
        if (!pose.atLeast(RankLook.ELITE)) {
            b.bend(new double[] {0.16, 0, z + 0.5, 0.13 * shrunk}, new double[] {-0.16, 0, z + 0.8, 0.1 * shrunk},
                    new double[] {-0.44, 0, z + 0.62, 0.02}, wind, 0, wind);
            return;
        }
        double high = pose.ranked(0, 0, 0, 0.95, 1.12) * shrunk;
        b.bend(new double[] {0.06, 0, z + 0.5, 0.12 * shrunk}, new double[] {-0.5, 0, z + high, 0.1 * shrunk},
                new double[] {0.16, 0, z + 1.16 * high, 0.03}, wind, pose.atLeast(RankLook.CHAMPION) ? 0.3 : 0, GOLD);
    }

    /** A place on a wind spirit's wisp, {@code a} radians round it and {@code out} from its middle, and how thick it is there. */
    private static double[] wisp(double a, double out, double z, double thick) {
        return new double[] {out * Math.cos(a) - 0.04, out * Math.sin(a), z, thick};
    }

    /**
     * The slow twin, a thunderhead of its own: a dark flat-bottomed base under a tower of a few great dark puffs, its two
     * eyes of the quick twin's yellow glowing low under a heavy brow, and over it all an anvil: one level shelf of cloud,
     * pale on its flat top and soft at its rim, spread wider than the tower. Under it a short curtain of rain falls
     * through the stride and one bolt of its twin's yellow strikes down from under one flank. It swells and its bolt flares as it
     * casts; it drifts apart as it dies.
     */
    private static Being thunder(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        double rumble = 0.03 * pose.step();
        double apart = 1 + 0.8 * gone;
        double size = (1 - 0.4 * gone) * (1 + 0.06 * cast);
        BeingSketch b = new BeingSketch().hover(0.85 + 0.04 * swell(pose, 0));
        if (gone == 0) {
            curtain(b, pose);
            bolt(b, cast, pose.atLeast(RankLook.CHAMPION));
        }
        b.cut(new double[] {rumble, 0, 0.7}, new double[] {rumble, 0, 1.02}, new double[] {0.8 * size * apart, 0.86 * size * apart},
                new double[] {0.72 * size * apart, 0.78 * size * apart}, 16, THUNDERHEAD_BASE);
        // A few great masses rather than many small ones, so the tower reads as one thunderhead and not a cluster.
        double[][] puffs = {{-0.36, 0.34, 1.3, 0.54}, {-0.4, -0.32, 1.34, 0.52}, {-0.28, 0.02, 1.92, 0.5}};
        for (int i = 0; i < puffs.length; i++) {
            double[] p = puffs[i];
            b.ball(p[0] * apart + rumble, p[1] * apart, p[2], p[3] * size * (1 + 0.04 * swell(pose, i / 3.0)), THUNDERHEAD);
        }
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(-0.1 * apart, -0.62 * apart, 1.02, 0.36 * size, THUNDERHEAD);
        }
        anvil(b, pose, rumble - 0.24 * apart, 2.36, size, apart, pose.atLeast(RankLook.ELITE));
        double eyes = 0.075 * (1 + 0.35 * cast);
        b.head(0.34 * apart + rumble, 0, 1.18, 0.66 * size, THUNDERHEAD,
                Face.hooded(BROW, 0.46, Face.Eyes.glowing(eyes, 0.38, 0.4 - 0.08 * cast, BOLT)));
        return b.shadow(1.05 * apart).done();
    }

    /**
     * The anvil over the slow twin's tower: one level shelf of cloud spread wider than the tower, its flat top pale and at
     * one height, its rim soft with small puffs flush with that top; a stronger twin's shelf is thicker.
     */
    private static void anvil(BeingSketch b, BeingPose pose, double x, double z, double size, double apart, boolean thick) {
        double rise = thick ? 0.26 : 0.2;
        double reach = 0.6 * size * apart;
        b.cut(new double[] {x, 0, z}, new double[] {x, 0, z + rise}, new double[] {reach, reach}, new double[] {reach, reach}, 20, ANVIL);
        int puffs = 9;
        for (int i = 0; i < puffs; i++) {
            double a = TAU * i / puffs + 0.2;
            double r = rise / 2 + (i % 3 == 0 ? 0.08 : i % 3 == 1 ? 0.03 : 0.05);
            // Each puff's top level with the shelf's, so the soft rim keeps the top a single line.
            b.ball(x + reach * Math.cos(a), reach * Math.sin(a), z + rise - r, r * (1 + 0.05 * swell(pose, i / 9.0)), ANVIL);
        }
    }

    /** A short curtain of rain under the slow twin's base, falling through the stride and slanting back as it drifts on. */
    private static void curtain(BeingSketch b, BeingPose pose) {
        int streaks = 9;
        for (int i = 0; i < streaks; i++) {
            double a = TAU * i / streaks + 0.3;
            double ring = 0.34 + 0.46 * ((i * 0.618) % 1);
            double fall = (pose.gait() + i * 0.37) % 1;
            double top = 0.5 - 0.9 * fall;
            double x = ring * Math.cos(a) - 0.1;
            double y = ring * Math.sin(a);
            b.shed(fall, streak -> streak.beam(x, y, top, x - 0.1, y, top - 0.48, 0.055, RAIN));
        }
    }

    /**
     * A bolt of light along {@code path} ({@code x, y, z} points), {@code from} thick at its first point and narrowing
     * evenly to {@code to} at its last, one tapering piece a stretch: pieces of steps in width leave a notch at each
     * step, which a rim round the outline draws as a seam.
     */
    private static void tapered(BeingSketch b, double[][] path, double from, double to, Color color) {
        int stretches = path.length - 1;
        for (int i = 0; i < stretches; i++) {
            double[] p = path[i];
            double[] q = path[i + 1];
            b.flow(p[0], p[1], p[2], from + (to - from) * i / stretches, q[0], q[1], q[2],
                    from + (to - from) * (i + 1) / stretches, color);
        }
    }

    /**
     * The slow twin's bolt, struck down from the underside of its base off to one flank, away from its face, in one still
     * zigzag that jags both along and across it, so it reads as a bolt whichever way the cloud drifts; it thickens as it
     * casts.
     */
    private static void bolt(BeingSketch b, double cast, boolean champion) {
        double[][] path = {{-0.2, 0.46, 0.66}, {0.08, 0.66, 0.3}, {-0.26, 0.6, 0.02}, {0.02, 0.84, -0.42}};
        tapered(b, path, 0.17 * (1 + 0.3 * cast), 0.03, BOLT);
        if (champion || cast > 0) {
            b.halo(-0.1, 0.66, 0.1, 0.6 + 0.6 * cast, BOLT, 0.3 + 0.3 * cast);
        }
    }

    /**
     * The quick twin, a bolt of lightning come alive: the bolt's own sign, a great jagged zigzag of yellow lying flat
     * over the ground under a deeper gold edge, so it reads as a bolt whichever way it runs, a white-hot core down its
     * middle and a short fork from each of its notches, lying in its plane. It glides still, its broad end first. Its
     * forks flick up and its light whitens as it casts; it dwindles and its light goes out as it dies.
     */
    private static Being lightning(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        Color yellow = BeingPainter.mix(new Color(255, 222, 84), Color.WHITE, 0.45 * cast);
        Color edge = BeingPainter.mix(new Color(232, 158, 36), yellow, 0.3 * cast);
        Color core = new Color(255, 253, 236);
        double fade = 1 - 0.8 * gone;
        double coreWide = pose.atLeast(RankLook.ELITE) ? 0.5 : pose.atLeast(RankLook.VETERAN) ? 0.42 : 0.32;
        BeingSketch b = new BeingSketch().hover(0.5 + 0.03 * swell(pose, 0));
        b.facet(edge, true, 0, 0, 0, sign(1.07 * fade, 1.1 * fade, 0.98))
                .facet(yellow, true, 0, 0, 0, sign(fade, fade, 1.0))
                .facet(core, true, 0, 0, 0, sign(0.86 * fade, coreWide * fade, 1.02));
        double flick = 0.6 * cast;
        double[][][] forks = {{at(-0.33 * fade, 0.56, 1), at(-0.56 * fade, 0.68, 1 + flick), at(-0.48 * fade, 0.8, 1 + flick)},
            {at(0.33 * fade, 0.4, 1), at(0.56 * fade, 0.3, 1 + flick), at(0.52 * fade, 0.44, 1 + flick)}};
        for (double[][] fork : forks) {
            tapered(b, fork, 0.07 * fade, 0.02, yellow);
        }
        double glow = (pose.atLeast(RankLook.CHAMPION) ? 0.4 : 0.26) * (1 - gone) + 0.25 * cast;
        b.halo(0, 0, 0.9, 1.3 + 0.6 * cast, yellow, glow);
        return b.shadow(0.9 * fade).done();
    }

    /**
     * The bolt's sign, broad end first: its corners {@code across} of its width aside and {@code along} of the way from
     * its broad end to its point, {@code wide} and {@code tall} of its full size, {@code lift} of its height.
     */
    private static List<double[]> sign(double tall, double wide, double lift) {
        List<double[]> sign = new ArrayList<>(SIGN.length);
        for (double[] corner : SIGN) {
            double[] point = at(corner[0] * wide, 0.5 + (corner[1] - 0.5) * tall, lift);
            sign.add(point);
        }
        return sign;
    }

    /**
     * A point on the quick twin's sign, {@code across} of its width aside and {@code along} of the way from its broad end to
     * its point, at {@code lift} of its height there: it lies nearly flat, its broad end a little higher.
     */
    private static double[] at(double across, double along, double lift) {
        double z = 0.7 + 0.12 * (1 - along);
        return new double[] {1.1 - 2.3 * along, 1.5 * across, z * lift};
    }
}
