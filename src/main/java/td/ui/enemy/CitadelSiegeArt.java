package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.CitadelFallDraw;
import td.ui.render.CitadelTracksDraw;
import td.ui.render.CitadelTracksDraw.Print;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;

/** Paints what the Citadel's march breaks and what its fall leaves: the ground it trod, its heap and the flag on that. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CitadelSiegeArt {

    private static final Color PIT = BossLooks.of(EnemyLook.CITADEL).dark();
    /** What the wedges of a trodden slab show, by how each lies to the light. */
    private static final Color[] PRESSED = {new Color(0x565C70), new Color(0x33384A), new Color(0x484E61)};
    /** The same wedges where the ground burns. */
    private static final Color[] CHARRED = {new Color(0x2B2A33), new Color(0x17161D), new Color(0x22212A)};
    /** How far toward its rim a burning slab's cracks reach, how wide they are at its middle, and the share of its life it fades out in. */
    private static final double CRACK = 0.86;
    private static final double CRACK_WIDE = 0.15;
    private static final double BURNT_OUT = 0.25;
    private static final Color STONE = new Color(0x8E9AB2);
    private static final Color SHADE = new Color(0x4A5168);
    private static final Color POLE = new Color(0xE8DCC0);
    private static final Color FLAG = new Color(0xFFC93C);
    private static final Color FOLD = new Color(0xE0922A);
    private static final int SLAB_CORNERS = 5;
    private static final double WEDGE_SHARE = 0.76;
    /** Where a stone lies, and its size. */
    private record Stone(double x, double y, double size) {
    }

    /** The stones of its heap, the farthest first, as shares of its reach. */
    private static final List<Stone> HEAP = List.of(
            new Stone(-0.1, -0.34, 0.3), new Stone(0.26, -0.28, 0.26), new Stone(-0.42, -0.14, 0.24), new Stone(0.05, -0.2, 0.36),
            new Stone(0.52, -0.06, 0.2), new Stone(-0.22, -0.04, 0.34), new Stone(0.28, 0, 0.32), new Stone(-0.56, 0.08, 0.2),
            new Stone(0.02, 0.1, 0.3), new Stone(-0.32, 0.18, 0.22), new Stone(0.4, 0.2, 0.2), new Stone(0.1, 0.28, 0.17));
    /** When in its fall, by its share: its stones are all down, the flag goes up, the flag is up, all of it goes. */
    private static final double DOWN = 0.1;
    private static final double FLAG_FROM = 0.2;
    private static final double GOES = 0.92;
    private static final int FOLDS = 6;

    private CitadelSiegeArt() {
    }

    /** The ground broken under its feet, cooling where it burns. */
    static void paintTracks(Graphics2D g2, CitadelTracksDraw tracks) {
        Color light = BossArt.lightOf(EnemyLook.CITADEL, true);
        for (Print print : tracks.prints()) {
            if (tracks.hot()) {
                burning(g2, print, BeingPainter.mix(PIT, light, 1 - print.gone() * print.gone()), Math.min(1, (1 - print.gone()) / BURNT_OUT) * tracks.alpha());
            } else {
                slab(g2, print, (1 - print.gone()) * tracks.alpha());
            }
        }
    }

    /** A slab of the ground trodden in: broken from off its middle into three wedges of unlike size. */
    private static void slab(Graphics2D g2, Print print, double alpha) {
        double[] heel = heel(print);
        double[][] rim = rim(print);
        g2.setColor(EnemyEffects.faded(PIT, 0.9 * alpha));
        g2.fill(FlatShapes.polygon(rim));
        wedge(g2, PRESSED[0], alpha, heel, rim[0], rim[1], rim[2]);
        wedge(g2, PRESSED[1], alpha, heel, rim[2], rim[3]);
        wedge(g2, PRESSED[2], alpha, heel, rim[3], rim[4], rim[0]);
    }

    /** The same slab charred, a fire of {@code light} in its cracks, widest where they meet and closed at its rim. */
    private static void burning(Graphics2D g2, Print print, Color light, double alpha) {
        double[] heel = heel(print);
        double[][] rim = rim(print);
        double[][][] wedges = {{heel, rim[0], rim[1], rim[2]}, {heel, rim[2], rim[3]}, {heel, rim[3], rim[4], rim[0]}};
        for (int i = 0; i < wedges.length; i++) {
            g2.setColor(EnemyEffects.faded(CHARRED[i], alpha));
            g2.fill(FlatShapes.polygon(wedges[i]));
        }
        g2.setColor(EnemyEffects.faded(light, alpha));
        g2.fill(FlatShapes.polygon(between(heel, rim[0], CRACK), into(heel, rim[1]), between(heel, rim[2], CRACK), into(heel, middle(rim[2], rim[3])),
                between(heel, rim[3], CRACK), into(heel, rim[4])));
    }

    private static double[] into(double[] heel, double[] toward) {
        return between(heel, toward, CRACK_WIDE);
    }

    private static double[] middle(double[] one, double[] other) {
        return between(one, other, 0.5);
    }

    private static double[] between(double[] from, double[] to, double share) {
        return new double[] {from[0] + (to[0] - from[0]) * share, from[1] + (to[1] - from[1]) * share};
    }

    /** Where a slab broke from. */
    private static double[] heel(Print print) {
        return onGround(print, turn(print) + 1, 0.4);
    }

    private static double[][] rim(Print print) {
        double[][] rim = new double[SLAB_CORNERS][];
        for (int i = 0; i < rim.length; i++) {
            rim[i] = onGround(print, turn(print) + (i + 0.6 * Noise.of(print.seed() + i + 7)) * EnemyEffects.TAU / rim.length,
                    0.95 + 0.6 * Noise.of(print.seed() + i + 20));
        }
        return rim;
    }

    private static double turn(Print print) {
        return Noise.of(print.seed()) * EnemyEffects.TAU;
    }

    /** One wedge, drawn in from {@code corners} toward its own middle. */
    private static void wedge(Graphics2D g2, Color tone, double alpha, double[]... corners) {
        double x = 0;
        double y = 0;
        for (double[] corner : corners) {
            x += corner[0] / corners.length;
            y += corner[1] / corners.length;
        }
        double[][] drawn = new double[corners.length][];
        for (int i = 0; i < corners.length; i++) {
            drawn[i] = new double[] {x + (corners[i][0] - x) * WEDGE_SHARE, y + (corners[i][1] - y) * WEDGE_SHARE};
        }
        g2.setColor(EnemyEffects.faded(tone, alpha));
        g2.fill(FlatShapes.polygon(drawn));
    }

    /** The point {@code out} of a print's size from its middle toward {@code angle}, on the ground as the eye sees it. */
    private static double[] onGround(Print print, double angle, double out) {
        return new double[] {print.x() + Math.cos(angle) * out * print.size(), print.y() + Math.sin(angle) * out * print.size() * 0.72};
    }

    /** Its stones come down in a heap, the fire dies in it, and a flag goes up over it. */
    static void paintFall(Graphics2D g2, CitadelFallDraw fall, int scale) {
        double t = fall.share();
        double r = fall.reach();
        double left = 1 - Easing.inOut(GOES, 1, t);
        double up = Easing.out((t - FLAG_FROM) / (CitadelFallDraw.FLAG_UP - FLAG_FROM));
        Glows.paint(g2, fall.x(), fall.y() - r * 0.15, r * 1.3, BossArt.lightOf(EnemyLook.CITADEL, true),
                (0.75 * (1 - Easing.inOut(0, CitadelFallDraw.FLAG_UP, t)) + 0.4 * up) * left);
        double down = Easing.clamp01(t / DOWN);
        for (int i = 0; i < HEAP.size(); i++) {
            double landed = Math.pow(Easing.clamp01(down * 1.8 - Noise.of(i) * 0.8), 2);
            if (landed > 0) {
                Stone h = HEAP.get(i);
                stone(g2, new Stone(fall.x() + h.x() * r, fall.y() + (h.y() - 0.9 * (1 - landed)) * r, h.size() * r * 1.3), i, left);
            }
            // The flag stands among the stones, those nearest the eye before its foot.
            if (i == HEAP.size() / 2 && up > 0) {
                flag(g2, fall, up, left, scale);
            }
        }
    }

    /** A block of masonry about its middle. */
    private static void stone(Graphics2D g2, Stone at, int seed, double alpha) {
        double half = at.size() / 2;
        double lean = (Noise.of(seed + 5) - 0.5) * half * 0.9;
        double[] left = {at.x() - half, at.y() - half * 0.3 + lean * 0.4};
        double[] top = {at.x() + lean, at.y() - half * 0.95};
        double[] right = {at.x() + half, at.y() - half * 0.4 - lean * 0.3};
        double[] middle = {at.x() - lean * 0.5, at.y() - half * 0.05};
        double tall = half * (0.8 + 0.4 * Noise.of(seed + 9));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(STONE, Color.WHITE, 0.3), alpha));
        g2.fill(FlatShapes.polygon(left, top, right, middle));
        g2.setColor(EnemyEffects.faded(STONE, alpha));
        g2.fill(FlatShapes.polygon(left, middle, down(middle, tall), down(left, tall * 0.8)));
        g2.setColor(EnemyEffects.faded(SHADE, alpha));
        g2.fill(FlatShapes.polygon(middle, right, down(right, tall * 0.8), down(middle, tall)));
    }

    private static double[] down(double[] point, double by) {
        return new double[] {point[0], point[1] + by};
    }

    /** The flag, {@code up} of the way up its pole, waving as it is. */
    private static void flag(Graphics2D g2, CitadelFallDraw fall, double up, double alpha, int scale) {
        double r = fall.reach();
        double x = fall.x() + r * 0.04;
        double foot = fall.y() - r * 0.05;
        double tip = foot - r * 1.5 * up;
        double wide = r * 0.04;
        g2.setColor(EnemyEffects.faded(POLE, alpha));
        g2.fill(FlatShapes.polygon(new double[] {x - wide, foot}, new double[] {x - wide * 0.6, tip}, new double[] {x + wide * 0.6, tip},
                new double[] {x + wide, foot}));
        double fold = r * 0.85 / FOLDS * Easing.clamp01(up * 1.5 - 0.5);
        double high = r * 0.5;
        // Each fold laps the next, so no seam shows between them.
        double laps = 0.009375 * scale;
        for (int i = 0; i < FOLDS; i++) {
            double here = wave(fall, i);
            double next = wave(fall, i + 1);
            // It ends in two points.
            double notch = i == FOLDS - 1 ? high * 0.5 : 0;
            double x0 = x + wide * 0.6 + i * fold;
            double top = tip + r * 0.04;
            g2.setColor(EnemyEffects.faded(next < here ? FLAG : FOLD, alpha));
            g2.fill(FlatShapes.polygon(new double[] {x0, top + here}, new double[] {x0 + fold + laps, top + next},
                    new double[] {x0 + fold * (notch > 0 ? 0.2 : 1) + laps, top + high / 2 + next},
                    new double[] {x0 + fold + laps, top + high + next}, new double[] {x0, top + high + here}));
        }
    }

    private static double wave(CitadelFallDraw fall, int i) {
        return Math.sin(i * 1.15 - fall.seconds() * 5) * fall.reach() * 0.055 * Math.min(1, i / 2.0);
    }
}
