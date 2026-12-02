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
    /** The slow twin's slate, which the quick twin's eyes share. */
    private static final Color SLATE = new Color(108, 120, 172);

    private StormBeings() {
    }

    static Map<EnemyLook, BeingDesign> designs() {
        return Map.of(
                EnemyLook.RAINCLOUD, StormBeings::raincloud,
                EnemyLook.RAINDROP, StormBeings::raindrop,
                EnemyLook.GALE, StormBeings::gale,
                EnemyLook.THUNDER, StormBeings::thunder,
                EnemyLook.LIGHTNING, StormBeings::lightning);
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
        double drop = pose.atLeast(RankLook.BOSS) ? 0.07 : 0.055;
        for (int i = 0; i < streaks; i++) {
            double a = TAU * i / streaks + 0.4;
            double ring = (0.42 + 0.28 * ((i * 0.618) % 1)) * s;
            double fall = (pose.gait() + i * 0.41) % 1;
            double top = 0.3 - (hover + 0.1) * fall;
            double length = 0.36 + 0.2 * gone;
            b.beam(ring * Math.cos(a), ring * Math.sin(a), top, ring * Math.cos(a) - 0.04, ring * Math.sin(a), top - length, drop,
                    RAIN);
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
        if (pose.atLeast(RankLook.BOSS)) {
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
            if (pose.atLeast(RankLook.BOSS) && gone == 0) {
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
     * The slow twin: one big dark thunderhead with a few smaller puffs breaking its outline, its frown the shadow of a
     * heavy brow with two eyes of the quick twin's yellow glowing low in it, and one bold bolt hanging under it that
     * changes through the stride. It swells and its bolt flares as it casts; it drifts apart as it dies.
     */
    private static Being thunder(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        int flicker = (int) Math.round(pose.gait() * 6) % 6;
        double rumble = 0.03 * pose.step();
        Color dark = new Color(78, 88, 134);
        Color pale = BeingPainter.mix(SLATE, new Color(196, 206, 236), 0.2);
        Color brow = new Color(54, 62, 104);
        double apart = 1 + 0.8 * gone;
        double size = (1 - 0.4 * gone) * (1 + 0.06 * cast);
        BeingSketch b = new BeingSketch().hover(0.85 + 0.04 * swell(pose, 0));
        if (gone == 0) {
            bolt(b, flicker, cast, pose.atLeast(RankLook.BOSS));
        }
        double[][] puffs = {{-0.62, 0.28, 1.15, 0.46, 0}, {-0.5, -0.3, 1.62, 0.44, 1}, {-0.22, 0.34, 1.88, 0.38, 1},
            {-0.66, -0.12, 1.94, 0.3, 1}};
        for (int i = 0; i < puffs.length; i++) {
            double[] p = puffs[i];
            b.ball(p[0] * apart + rumble, p[1] * apart, p[2], p[3] * size * (1 + 0.05 * swell(pose, i / 4.0)), p[4] == 0 ? dark : pale);
        }
        if (pose.atLeast(RankLook.VETERAN)) {
            b.ball(-0.1 * apart, -0.5 * apart, 0.78, 0.4 * size, dark);
        }
        if (pose.atLeast(RankLook.ELITE)) {
            b.ball(0.05 * apart, -0.1, 2.1, 0.3 * size, pale);
        }
        double eyes = 0.075 * (1 + 0.35 * cast);
        b.head(0.12 * apart + rumble, 0, 1.18, 0.92 * size, SLATE,
                Face.hooded(brow, 0.46, Face.Eyes.glowing(eyes, 0.36, 0.42 - 0.08 * cast, BOLT)));
        return b.shadow(1.0 * apart).done();
    }

    /**
     * A bolt of light along {@code path} ({@code x, y, z} points), {@code from} thick at its first point and narrowing
     * evenly to {@code to} at its last, in short flat pieces that join into one shape.
     */
    private static void tapered(BeingSketch b, double[][] path, double from, double to, Color color) {
        int pieces = 5;
        int all = pieces * (path.length - 1);
        for (int i = 0; i + 1 < path.length; i++) {
            double[] p = path[i];
            double[] q = path[i + 1];
            for (int j = 0; j < pieces; j++) {
                double t0 = (double) j / pieces;
                double t1 = (double) (j + 1) / pieces;
                double r = from + (to - from) * (i * pieces + j) / (all - 1);
                b.beam(p[0] + (q[0] - p[0]) * t0, p[1] + (q[1] - p[1]) * t0, p[2] + (q[2] - p[2]) * t0, p[0] + (q[0] - p[0]) * t1,
                        p[1] + (q[1] - p[1]) * t1, p[2] + (q[2] - p[2]) * t1, r, color);
            }
        }
    }

    /** The slow twin's bolt, hanging from under its brow in one zigzag that changes with every pose of the stride. */
    private static void bolt(BeingSketch b, int flicker, double cast, boolean boss) {
        double side = flicker % 2 == 0 ? 1 : -1;
        double reach = flicker % 3 == 0 ? 1 : 0.85;
        double[][] path = {{0.7, 0, 0.3}, {1.0, 0.24 * side, -0.08}, {0.72, -0.14 * side, -0.42}, {1.02, 0.16 * side, -0.84 * reach}};
        tapered(b, path, 0.18 * (1 + 0.3 * cast), 0.03, BOLT);
        if (boss || cast > 0) {
            b.halo(0.86, 0, -0.25, 0.6 + 0.6 * cast + 0.12 * (flicker % 2), BOLT, 0.3 + 0.3 * cast);
        }
    }

    /**
     * The quick twin, a bolt of lightning come alive: its body one thick zigzag of yellow with a white-hot core, from a
     * small round head with eyes of the slow twin's slate back to a point, flipping through the stride. Its tail flicks up
     * and its light whitens as it casts; its light goes out as it dies.
     */
    private static Being lightning(BeingPose pose) {
        double gone = pose.death();
        double cast = pose.cast();
        double step = pose.step();
        int flicker = (int) Math.round(pose.gait() * 6) % 6;
        double side = flicker % 2 == 0 ? 1 : -1;
        Color yellow = BeingPainter.mix(new Color(255, 235, 120), Color.WHITE, 0.45 * cast);
        Color light = BeingPainter.mix(yellow, SLATE, 0.7 * gone);
        Color core = BeingPainter.mix(new Color(255, 252, 230), SLATE, 0.7 * gone);
        Color eye = BeingPainter.mix(SLATE, Color.BLACK, 0.5);
        double fade = 1 - 0.4 * gone;
        BeingSketch b = new BeingSketch().hover(0.5 + 0.06 * step);
        double flick = 0.45 * cast;
        // The bolt's glyph: a stroke back and aside, a jog straight across, a second stroke back and aside to a point.
        double[][] bolt = {{0.45, -0.34 * side, 1.2}, {-0.25, 0.36 * side, 1.22}, {-0.25, -0.22 * side, 1.22 + 0.2 * flick},
            {-1.2, 0.5 * side, 1.25 + flick}};
        double thick = 0.27 * fade;
        double inner = (pose.atLeast(RankLook.VETERAN) ? 0.12 : 0.085) * fade;
        for (int i = 0; i < 2; i++) {
            double[] p = bolt[i];
            double[] q = bolt[i + 1];
            b.beam(p[0], p[1], p[2], q[0], q[1], q[2], thick, light);
        }
        tapered(b, new double[][] {bolt[2], bolt[3]}, thick, 0.03, light);
        for (int i = 0; i < 2; i++) {
            double[] p = bolt[i];
            double[] q = bolt[i + 1];
            b.beam(p[0], p[1], p[2] + 0.08, q[0], q[1], q[2] + 0.08, inner, core);
        }
        double[] end = {bolt[2][0] + 0.6 * (bolt[3][0] - bolt[2][0]), bolt[2][1] + 0.6 * (bolt[3][1] - bolt[2][1]),
            bolt[2][2] + 0.6 * (bolt[3][2] - bolt[2][2]) + 0.08};
        tapered(b, new double[][] {{bolt[2][0], bolt[2][1], bolt[2][2] + 0.08}, end}, inner, 0.02, core);
        double hx = 0.56;
        double hz = 1.25;
        double hr = 0.4 * (1 - 0.15 * gone);
        b.head(hx, 0, hz, hr, light, Face.bare(Face.Eyes.dark(0.12, 0.42, 0.4, eye)));
        if (pose.atLeast(RankLook.ELITE)) {
            double tip = 0.06 * side;
            Color crest = BeingPainter.mix(SLATE, light, 0.3);
            b.limb(hx - 0.05, 0, hz + hr * 0.8, 0.1 * fade, hx - 0.3, tip, hz + hr + 0.4, 0.07 * fade, crest)
                    .limb(hx - 0.3, tip, hz + hr + 0.4, 0.07 * fade, hx - 0.18, -tip, hz + hr + 0.7, 0.03 * fade, crest);
        }
        double glow = (pose.atLeast(RankLook.BOSS) ? 0.45 : 0.3) * (1 - gone) + 0.25 * cast;
        b.halo(-0.1, 0, 1.2, 1.35 + 0.6 * cast, light, glow);
        return b.shadow(0.8).done();
    }
}
