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
    /** The slow twin's dark thunderhead, its darker base and brow, and its anvil, which its light shows pale on top. */
    private static final Color THUNDERHEAD = new Color(58, 64, 104);
    private static final Color THUNDERHEAD_BASE = new Color(40, 44, 76);
    private static final Color BROW = new Color(30, 32, 58);
    private static final Color ANVIL = new Color(136, 148, 198);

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

    /** A small sleepy cloud: puffs that swell in turn, small calm eyes, and blue rain falling under it; it rains itself out. */
    private static Being raincloud(BeingPose pose) {
        double gone = pose.death();
        double s = 1 - 0.5 * gone;
        Color grey = new Color(150, 165, 192);
        Color pale = BeingPainter.mix(grey, Color.WHITE, 0.2);
        Color belly = BeingPainter.mix(grey, new Color(60, 72, 110), 0.4);
        Color eye = new Color(36, 44, 70);
        double hover = 0.95;
        BeingSketch b = new BeingSketch().hover(hover + 0.05 * swell(pose, 0));
        // Rain falls round the cloud's rim, where it shows below the cloud on the near side.
        int streaks = 6 + (pose.atLeast(RankLook.ELITE) ? 2 : 0) + (int) Math.round(5 * gone);
        double drop = pose.atLeast(RankLook.CHAMPION) ? 0.07 : 0.055;
        for (int i = 0; i < streaks; i++) {
            double a = TAU * i / streaks + 0.4;
            double ring = (0.42 + 0.28 * ((i * 0.618) % 1)) * s;
            double fall = (pose.gait() + i * 0.41) % 1;
            double top = 0.3 - (hover + 0.1) * fall;
            double length = 0.36 + 0.2 * gone;
            b.shed(fall, streak -> streak.beam(ring * Math.cos(a), ring * Math.sin(a), top, ring * Math.cos(a) - 0.04,
                    ring * Math.sin(a), top - length, drop, RAIN));
        }
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(-0.1 * s, 0.32 * s, 0.6, 0.34 * s, belly).ball(-0.1 * s, -0.32 * s, 0.6, 0.34 * s, belly);
        }
        b.ball(-0.48 * s, 0, 1.1, 0.5 * s * (1 + 0.06 * swell(pose, 0.1)), grey)
                .ball(-0.3 * s, 0.6 * s, 0.85, 0.4 * s * (1 + 0.08 * swell(pose, 0.35)), grey)
                .ball(-0.3 * s, -0.6 * s, 0.85, 0.4 * s * (1 + 0.08 * swell(pose, 0.6)), grey)
                .ball(-0.38 * s, 0.05 * s, 1.6, 0.36 * s * (1 + 0.07 * swell(pose, 0.85)), pale);
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(-0.56 * s, -0.26 * s, 1.68, 0.26 * s, pale);
        }
        double hr = 0.68 * s;
        double hz = 1.0;
        b.head(0.06 * s, 0, hz, hr, grey, Face.bare(Face.Eyes.dark(0.12 * s, 0.42, 0.55, eye)));
        if (pose.atLeast(RankLook.CHAMPION)) {
            b.lamp(-0.42 * s, -0.3 * s, 1.95, 0.07 * s, BOLT).lamp(-0.3 * s, 0.32 * s, 1.85, 0.06 * s, BOLT)
                    .halo(-0.36 * s, 0, 1.9, 0.4 * s, BOLT, 0.25);
        }
        return b.shadow(0.85 * s).done();
    }

    /** One quick drop: a round blue body with two eyes, its tip trailing up behind it; it splashes flat. */
    private static Being raindrop(BeingPose pose) {
        double gone = pose.death();
        double step = pose.step();
        Color water = new Color(110, 170, 255);
        Color eye = new Color(20, 40, 92);
        BeingSketch b = new BeingSketch()
                .hover(0.5 + 0.15 * step)
                .sheerLimb(-0.2, 0, 0.74, 0.5, -1.02, -0.14 * step, 1.08 - 0.1 * step, 0.05, water, 0.92)
                .sheerHead(0.06, 0, 0.78, 0.64, water, 0.92, Face.bare(Face.Eyes.dark(0.17, 0.42, 0.4, eye)));
        if (gone > 0) {
            for (int side = -1; side <= 1; side += 2) {
                b.ball(0.1, side * (0.5 + 0.9 * gone), 0.5 + 0.6 * gone, 0.16 * (1 - gone), water);
            }
            return b.shadow(0.6).sinking(Math.min(1, gone * 1.25));
        }
        return b.shadow(0.6).done();
    }

    /**
     * A little wind spirit: a round pale face on a small funnel of wind, three curled wisps wound round the funnel that
     * turn through the stride, each coming round to where the next stood. They wind tighter and rise round the face as it
     * gathers a gust; they unwind and thin away as it dies.
     */
    private static Being gale(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        Color wind = new Color(180, 232, 222);
        Color face = BeingPainter.mix(wind, Color.WHITE, 0.3);
        Color deep = new Color(90, 160, 150);
        Color eye = new Color(28, 76, 74);
        double bob = 0.05 * swell(pose, 0);
        double turn = TAU * pose.gait() / 3 + 0.9 * cast;
        double gather = 1 - 0.16 * cast;
        double spread = 1 + 0.9 * gone;
        double thin = 1 - 0.7 * gone;
        BeingSketch b = new BeingSketch().hover(0.3 + bob);
        b.sheerLimb(0, 0, 0.95, 0.32 * thin, -0.06, 0.05 * pose.step(), 0.08, 0.06, wind, 0.85);
        // Each wisp is a comma: thick at its root by the funnel, sweeping out and round to a thin tip.
        int pieces = 7;
        for (int k = 0; k < 3; k++) {
            double a0 = turn + k * TAU / 3;
            double z0 = 0.55 + 0.14 * k + 0.22 * cast + bob;
            for (int j = 0; j < pieces; j++) {
                double[] from = wisp((double) j / pieces, a0, z0, gather * spread);
                double[] to = wisp((double) (j + 1) / pieces, a0, z0, gather * spread);
                Color c = j + 2 >= pieces && pose.atLeast(RankLook.VETERAN) ? deep : wind;
                b.limb(from[0], from[1], from[2], from[3] * thin, to[0], to[1], to[2], to[3] * thin, c);
            }
            if (pose.atLeast(RankLook.CHAMPION) && gone == 0) {
                double[] tip = wisp(1, a0, z0, gather);
                b.lamp(tip[0], tip[1], tip[2] + 0.06, 0.08, BOLT);
            }
        }
        double hz = 1.25 + 0.08 * cast + bob;
        double hr = 0.56 * (1 - 0.3 * gone);
        if (pose.atLeast(RankLook.ELITE)) {
            b.limb(-0.1, 0, hz + 0.4, 0.13, -0.34, 0, hz + 0.64, 0.08, deep).limb(-0.34, 0, hz + 0.64, 0.08, -0.5, 0, hz + 0.5, 0.05, deep);
        }
        b.head(0.06, 0, hz, hr, face, Face.bare(Face.Eyes.dark(0.11, 0.42, 0.45, eye)));
        if (cast > 0) {
            b.halo(0, 0, hz - 0.2, 0.9 + 0.5 * cast, wind, 0.4 * cast);
        }
        return b.shadow(0.7).done();
    }

    /** A point {@code t} of the way along a wind spirit's wisp rooted at {@code a0}, and its thickness there. */
    private static double[] wisp(double t, double a0, double z0, double scale) {
        double r = (0.3 + 0.72 * Math.sin(Math.PI * 0.62 * t)) * scale;
        double a = a0 + 1.9 * t;
        return new double[] {r * Math.cos(a), r * Math.sin(a), z0 + 0.25 * t * t, 0.21 - 0.14 * t};
    }

    /**
     * The slow twin, a thunderhead of its own: a dark flat-bottomed base under a tower of a few great dark puffs, its two
     * eyes of the quick twin's yellow glowing low under a heavy brow, and over it all an anvil: one level shelf of cloud,
     * pale on its flat top and soft at its rim, spread wider than the tower. Under it a short curtain of rain falls through the stride and one bolt of its twin's yellow strikes down from under one flank. It
     * swells and its bolt flares as it casts; it drifts apart as it dies.
     */
    private static Being thunder(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        double rumble = 0.03 * pose.step();
        double apart = 1 + 0.8 * gone;
        double size = (1 - 0.4 * gone) * (1 + 0.06 * cast);
        BeingSketch b = new BeingSketch().hover(0.85 + 0.04 * swell(pose, 0));
        if (gone == 0) {
            rain(b, pose);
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
    private static void rain(BeingSketch b, BeingPose pose) {
        int streaks = 9;
        for (int i = 0; i < streaks; i++) {
            double a = TAU * i / streaks + 0.3;
            double ring = 0.34 + 0.46 * ((i * 0.618) % 1);
            double fall = (pose.gait() + i * 0.37) % 1;
            double top = 0.5 - 0.9 * fall;
            double x = ring * Math.cos(a) - 0.1;
            double y = ring * Math.sin(a);
            b.beam(x, y, top, x - 0.1, y, top - 0.48, 0.055, RAIN);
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
        // Begun at its point, so that its first three corners and its last three both turn as the whole sign does.
        double[][] corners = {{-0.15, 1}, {0.33, 0.4}, {0.03, 0.4}, {0.21, 0}, {0.11, 0}, {-0.33, 0.56}, {-0.03, 0.56}};
        List<double[]> sign = new ArrayList<>(corners.length);
        for (double[] corner : corners) {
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
