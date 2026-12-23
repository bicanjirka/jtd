package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.EnemyLook;
import td.ui.render.GlassTurnDraw;
import td.ui.render.StasisPaneDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Paints the brass frame the Keeper stands held in, a pane of glass in it, and the same frame become its hourglass as its
 * glass turns over. What faces up is lit, however the frame hangs.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class KeeperGlassArt {

    private static final Color BRASS_DEEP = BossLooks.of(EnemyLook.KEEPER).material().dark();
    private static final Color BRASS_DARK = BeingPainter.mix(BRASS_DEEP, Color.BLACK, 0.4);
    private static final Color BRASS = BeingPainter.mix(BRASS_DEEP, KeeperArt.SAND, 0.75);
    private static final Color GLASS = new Color(168, 206, 206);
    private static final Color GLASS_DEEP = new Color(74, 104, 112);
    private static final Color GLASS_LIGHT = new Color(236, 250, 255);
    /** Where an end's plate begins, and how far out the posts and the glass stand, as shares of the frame. */
    private static final double PLATE = 0.83;
    private static final double POST_IN = 0.76;
    private static final double POST_OUT = 0.93;
    private static final double BULB = 0.7;
    private static final double WAIST = 0.07;
    /** How far the pane it stands in is drawn in at its waist, and how much of its height that takes. */
    private static final double HELD_WAIST = 0.6;
    private static final double HELD_NECK = 0.62;
    private static final int HELD_STEPS = 16;
    /** How much of its bulb the sand fills. */
    private static final double FULL = 0.72;
    private static final double SWUNG = 0.66;

    private KeeperGlassArt() {
    }

    static void paintPane(Graphics2D g2, StasisPaneDraw pane) {
        double tall = (pane.foot() - pane.top()) / 2.0;
        double wide = pane.reach();
        double alpha = pane.alpha();
        double glass = Easing.inOut(0.7, 1, pane.closed());
        AffineTransform board = g2.getTransform();
        g2.translate(pane.x(), pane.foot() - tall);
        double low = tall * PLATE;
        double side = wide * POST_IN;
        if (pane.behind()) {
            double clear = low - 2 * low * glass;
            AuraShapes.fill(g2, GLASS, 0.24 * alpha, held(-side, low, clear));
            AuraShapes.fill(g2, BRASS_DARK, 0.27 * alpha, held(side, low, clear));
            g2.setTransform(board);
            return;
        }
        AuraShapes.fill(g2, GLASS_LIGHT, 0.55 * glass * alpha, FlatShapes.polygon(new double[] {-side * 0.84, -low * 0.86}, new double[] {-side * 0.5, -low * 0.86},
                new double[] {-side * 0.76, -low * 0.42}));
        double risen = low - 2 * low * Easing.inOut(0.2, 0.6, pane.closed());
        double lit = low - 2 * low * pane.lit() * pane.closed();
        for (int post = -1; post <= 1; post += 2) {
            AuraShapes.fill(g2, post < 0 ? BRASS : BRASS_DEEP, alpha, block(post * wide * POST_IN, risen, post * wide * POST_OUT, low));
            AuraShapes.fill(g2, KeeperArt.GRAIN, alpha, block(post * wide * (POST_IN + 0.045), Math.max(risen, lit), post * wide * (POST_OUT - 0.045), low));
            AuraShapes.fill(g2, KeeperArt.GRAIN, pane.flare() * alpha, block(post * wide * POST_IN, risen, post * wide * POST_OUT, low));
        }
        paintPlate(g2, 1, wide * Easing.out(pane.closed() / 0.3), tall, 1, pane.flare(), alpha);
        paintPlate(g2, -1, wide * Easing.out((pane.closed() - 0.55) / 0.25), tall, 1, pane.flare(), alpha);
        g2.setTransform(board);
    }

    /**
     * Its waist closes as its foot fills with sand; it swings end over end, the sand keeping its level, then runs from the
     * end now over the other.
     */
    static void paintTurn(Graphics2D g2, GlassTurnDraw glass) {
        double turn = Math.PI * Easing.inOut(glass.turned() / SWUNG);
        double run = Easing.clamp01((glass.turned() - SWUNG * 0.8) / (1 - SWUNG * 0.8));
        double up = Math.cos(turn);
        double wide = glass.wide();
        double tall = glass.reach();
        double alpha = glass.alpha();
        double solid = 0.3 + 0.7 * glass.gathered();
        AffineTransform frame = AffineTransform.getTranslateInstance(glass.x(), glass.y());
        frame.rotate(turn);
        AffineTransform board = g2.getTransform();
        g2.transform(frame);
        double waist = wide * (POST_IN * HELD_WAIST + (WAIST - POST_IN * HELD_WAIST) * Easing.inOut(glass.gathered()));
        for (int half = -1; half <= 1; half += 2) {
            Path2D.Double bulbs = AuraShapes.path();
            for (int end = -1; end <= 1; end += 2) {
                AuraShapes.add(bulbs, new double[] {0, 0}, new double[] {half * waist, 0}, new double[] {half * wide * BULB, end * tall * 0.52},
                        new double[] {half * wide * BULB, end * tall * PLATE}, new double[] {0, end * tall * PLATE});
            }
            AuraShapes.fill(g2, BeingPainter.mix(GLASS_DEEP, GLASS, (1 - half * up) / 2), solid * alpha, bulbs);
        }
        g2.setTransform(board);
        paintSand(g2, bulb(frame, 1, waist, wide, tall), FULL * glass.gathered() * (1 - 0.55 * run), alpha);
        paintSand(g2, bulb(frame, -1, waist, wide, tall), 0.4 * run, alpha);
        if (run > 0) {
            AuraShapes.fill(g2, KeeperArt.GRAIN, alpha, block(glass.x() - waist * 0.55, glass.y() - waist, glass.x() + waist * 0.55,
                    glass.y() + tall * PLATE * Easing.inOut(run * 3)));
        }
        g2.transform(frame);
        for (int end = -1; end <= 1; end += 2) {
            AuraShapes.fill(g2, GLASS_LIGHT, 0.75 * glass.gathered() * alpha, FlatShapes.polygon(new double[] {-wide * 0.6, end * tall * 0.8},
                    new double[] {-wide * 0.38, end * tall * 0.8}, new double[] {-wide * 0.6, end * tall * 0.5}));
        }
        for (int post = -1; post <= 1; post += 2) {
            AuraShapes.fill(g2, BeingPainter.mix(BRASS_DEEP, BRASS, (1 - post * up) / 2), alpha,
                    block(post * wide * POST_IN, -tall * PLATE, post * wide * POST_OUT, tall * PLATE));
        }
        paintPlate(g2, 1, wide, tall, up, 0, alpha);
        paintPlate(g2, -1, wide, tall, up, 0, alpha);
        g2.setTransform(board);
    }

    /** The brass plate at the frame's {@code end}, {@code up} how far upright the frame hangs, 1 to -1 turned over. */
    private static void paintPlate(Graphics2D g2, int end, double wide, double tall, double up, double flare, double alpha) {
        if (wide <= 0) {
            return;
        }
        double lit = (1 - end * up) / 2;
        double middle = tall * (1 + PLATE) / 2;
        AuraShapes.fill(g2, tone(lit, flare), alpha, FlatShapes.polygon(new double[] {-wide, end * middle}, new double[] {-wide * 0.94, end * tall},
                new double[] {wide * 0.94, end * tall}, new double[] {wide, end * middle}));
        AuraShapes.fill(g2, tone(1 - lit, flare), alpha, block(-wide, end * tall * PLATE, wide, end * middle));
    }

    private static Color tone(double lit, double flare) {
        return BeingPainter.mix(BeingPainter.mix(BRASS_DEEP, KeeperArt.GRAIN, lit * 0.8), KeeperArt.GRAIN, flare);
    }

    /** Sand lying {@code full} deep in {@code bulb}, level however the glass hangs. */
    private static void paintSand(Graphics2D g2, List<double[]> bulb, double full, double alpha) {
        if (full <= 0) {
            return;
        }
        double high = Double.MAX_VALUE;
        double low = -Double.MAX_VALUE;
        for (double[] corner : bulb) {
            high = Math.min(high, corner[1]);
            low = Math.max(low, corner[1]);
        }
        double level = low - (low - high) * full;
        AuraShapes.fill(g2, KeeperArt.GRAIN, alpha, below(bulb, level));
        AuraShapes.fill(g2, KeeperArt.SAND, alpha, below(bulb, level + (low - high) * 0.1 * Math.min(1, full * 4)));
    }

    /** The corners of the room for sand in one bulb, as the glass hangs on the board. */
    private static List<double[]> bulb(AffineTransform frame, int end, double waist, double wide, double tall) {
        double side = wide * BULB * 0.86;
        double[] corners = {waist * 0.6, 0, side, end * tall * 0.53, side, end * tall * PLATE, -side, end * tall * PLATE, -side, end * tall * 0.53,
            -waist * 0.6, 0};
        frame.transform(corners, 0, corners, 0, corners.length / 2);
        List<double[]> bulb = new ArrayList<>(corners.length / 2);
        for (int i = 0; i < corners.length; i += 2) {
            bulb.add(new double[] {corners[i], corners[i + 1]});
        }
        return bulb;
    }

    /** What of the many-sided {@code shape}, bulging everywhere, lies below {@code level}. */
    private static Path2D.Double below(List<double[]> shape, double level) {
        Path2D.Double below = AuraShapes.path();
        double[] before = shape.getLast();
        for (double[] corner : shape) {
            if (before[1] > level != corner[1] > level) {
                double share = (level - before[1]) / (corner[1] - before[1]);
                FlatShapes.to(below, before[0] + (corner[0] - before[0]) * share, level);
            }
            if (corner[1] > level) {
                FlatShapes.to(below, corner[0], corner[1]);
            }
            before = corner;
        }
        return below;
    }

    /** One half of the pane, out to {@code side} and drawn in at its waist, from its foot at {@code low} up to {@code high}. */
    private static Path2D.Double held(double side, double low, double high) {
        double waist = side * HELD_WAIST;
        Path2D.Double half = AuraShapes.path();
        half.moveTo(0, low);
        half.lineTo(side, low);
        for (int i = 1; i <= HELD_STEPS; i++) {
            double y = low + (high - low) * i / HELD_STEPS;
            half.lineTo(waist + (side - waist) * Easing.inOut(Math.abs(y) / low / HELD_NECK), y);
        }
        half.lineTo(0, high);
        half.closePath();
        return half;
    }

    private static Path2D.Double block(double x0, double y0, double x1, double y1) {
        return FlatShapes.polygon(new double[] {x0, y0}, new double[] {x1, y0}, new double[] {x1, y1}, new double[] {x0, y1});
    }
}
