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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints what the Citadel's march breaks and what its fall leaves: the ground it trod, its heap and the flag on that. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CitadelSiegeArt {

    private static final Color PIT = BossLooks.of(EnemyLook.CITADEL).dark();
    private static final Color LIP = new Color(0x6E748C);
    private static final Color STONE = new Color(0x8E9AB2);
    private static final Color SHADE = new Color(0x4A5168);
    private static final Color POLE = new Color(0xE8DCC0);
    private static final Color FLAG = new Color(0xFFC93C);
    private static final Color FOLD = new Color(0xE0922A);
    private static final int PRINT_POINTS = 6;
    private static final int SHARDS = 5;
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
    private static final double FLAG_UP = 0.32;
    private static final double GOES = 0.92;
    private static final int FOLDS = 6;

    private CitadelSiegeArt() {
    }

    /** The ground broken under its feet, cooling where it burns. */
    static void paintTracks(Graphics2D g2, CitadelTracksDraw tracks) {
        Color light = BossArt.lightOf(EnemyLook.CITADEL, true);
        Stroke stroke = g2.getStroke();
        for (Print print : tracks.prints()) {
            double left = (1 - print.gone()) * tracks.alpha();
            Color lip = tracks.hot() ? BeingPainter.mix(LIP, light, 1 - print.gone()) : LIP;
            g2.setStroke(new BasicStroke((float) (print.size() * 0.09), BasicStroke.CAP_ROUND, BasicStroke.JOIN_MITER));
            g2.setColor(EnemyEffects.faded(lip, 0.75 * left));
            for (int i = 0; i < SHARDS; i++) {
                double angle = i * EnemyEffects.TAU / SHARDS + Noise.of(print.seed() + i) * 1.2;
                double far = print.size() * (1.2 + 0.7 * Noise.of(print.seed() + i + 20));
                Path2D.Double crack = new Path2D.Double();
                crack.moveTo(print.x(), print.y());
                crack.lineTo(print.x() + Math.cos(angle - 0.2) * far * 0.6, print.y() + Math.sin(angle - 0.2) * far * 0.45);
                crack.lineTo(print.x() + Math.cos(angle) * far, print.y() + Math.sin(angle) * far * 0.72);
                g2.draw(crack);
            }
            Path2D.Double pit = BossShapes.jagged(print.x(), print.y(), print.size(), PRINT_POINTS, 0.6);
            g2.setColor(EnemyEffects.faded(PIT, 0.9 * left));
            g2.fill(pit);
            g2.setColor(EnemyEffects.faded(lip, 0.8 * left));
            g2.draw(pit);
        }
        g2.setStroke(stroke);
    }

    /** Its stones come down in a heap, the fire dies in it, and a flag goes up over it. */
    static void paintFall(Graphics2D g2, CitadelFallDraw fall, int scale) {
        double t = fall.share();
        double r = fall.reach();
        double left = 1 - Easing.inOut(GOES, 1, t);
        double up = Easing.out((t - FLAG_FROM) / (FLAG_UP - FLAG_FROM));
        Glows.paint(g2, fall.x(), fall.y() - r * 0.15, r * 1.3, BossArt.lightOf(EnemyLook.CITADEL, true),
                (0.75 * (1 - Easing.inOut(0, FLAG_UP, t)) + 0.4 * up) * left);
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
