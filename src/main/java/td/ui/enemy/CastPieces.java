package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.FlatShapes;
import td.ui.render.CastLook;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/**
 * The piece a family of casts is told by, flat in two tones: a leaf heals, a plate shields, a chevron quickens, a dart
 * calls, a gust shoves, an arrow run back rewinds, a crooked bolt hexes and a splinter of ice freezes. Each is drawn a
 * unit long round its middle, its way out to the right.
 */
final class CastPieces {

    private static final double LIT = 0.5;
    private static final double SHADED = 0.35;
    /** A tear's half length and half width, and how much smaller the dark in it is. */
    private static final double TEAR_LONG = 0.62;
    private static final double TEAR_WIDE = 0.27;
    static final double TEAR_INNER = 0.62;
    /** A wisp's half length and half width, how far it winds aside, and how steeply. */
    private static final int WISP_STEPS = 14;
    private static final double WISP_LONG = 0.68;
    private static final double WISP_WIDE = 0.2;
    private static final double WISP_WIND = 0.34;
    private static final double WISP_WINDS = -1.6;

    private CastPieces() {
    }

    /** One piece of {@code look} round {@code x, y}, {@code size} large, pointing {@code way}. */
    static void paint(Graphics2D g2, CastLook look, Color color, double x, double y, double size, double way) {
        if (size <= 0) {
            return;
        }
        AffineTransform board = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(way);
        g2.scale(size, size);
        Color lit = BeingPainter.mix(color, Color.WHITE, LIT);
        Color shaded = BeingPainter.mix(color, Color.BLACK, SHADED);
        switch (look) {
            case HEAL -> {
                fill(g2, leaf(-1), lit);
                fill(g2, leaf(1), color);
                fill(g2, FlatShapes.sliver(-0.78, 0, -0.3, 0, 0.16), shaded);
            }
            case WARD -> {
                fill(g2, plate(0.26, -0.14, 0.62), color);
                fill(g2, plate(0.26, 0.08, 0.62), lit);
            }
            case BOON -> {
                fill(g2, chevron(-1), lit);
                fill(g2, chevron(1), color);
            }
            case SUMMON -> {
                fill(g2, tear(TEAR_LONG, TEAR_WIDE), lit);
                fill(g2, tear(TEAR_LONG * TEAR_INNER, TEAR_WIDE * TEAR_INNER), shaded);
            }
            case SHOVE -> {
                gust(g2, 0.6, 0.02, 0.34, lit);
                fill(g2, FlatShapes.sliver(-0.85, -0.34, 0.2, -0.34, 0.17), color);
            }
            case REWIND -> {
                fill(g2, run(), color);
                fill(g2, FlatShapes.polygon(new double[] {0.04, -0.72}, new double[] {0.36, -0.12}, new double[] {-0.28, -0.12}), lit);
            }
            case HEX -> {
                fill(g2, wisp(0.1), shaded);
                fill(g2, wisp(0), lit);
            }
            case FROST -> {
                splinter(g2, 0, 0.6, 0.2, lit, color);
                splinter(g2, 0.3, 0.34, 0.13, lit, color);
            }
        }
        g2.setTransform(board);
    }

    private static void fill(Graphics2D g2, Path2D.Double shape, Color color) {
        g2.setColor(color);
        g2.fill(shape);
    }

    /** One half of a leaf on its stem, broad near its foot. */
    private static Path2D.Double leaf(int side) {
        Path2D.Double leaf = new Path2D.Double();
        leaf.moveTo(-0.44, 0);
        leaf.curveTo(-0.34, side * 0.5, 0.16, side * 0.52, 0.66, 0);
        leaf.closePath();
        return leaf;
    }

    /** A plate across the way out, bulging {@code out} outward from {@code back}. */
    private static Path2D.Double plate(double out, double back, double half) {
        Path2D.Double plate = new Path2D.Double();
        plate.moveTo(back - 0.16, -half);
        plate.lineTo(0.04, -half);
        plate.quadTo(out * 2 - 0.04, 0, 0.04, half);
        plate.lineTo(back - 0.16, half);
        plate.quadTo(back + out, 0, back - 0.16, -half);
        plate.closePath();
        return plate;
    }

    private static Path2D.Double chevron(int side) {
        return FlatShapes.polygon(new double[] {0.5, 0}, new double[] {-0.12, side * 0.56}, new double[] {-0.46, side * 0.56},
                new double[] {0.08, 0});
    }

    /** A jagged tear along the way out, {@code half} long to a side and {@code wide} across its half. */
    static Path2D.Double tear(double half, double wide) {
        return FlatShapes.polygon(new double[] {half, wide * 0.1}, new double[] {half * 0.52, wide * 0.62}, new double[] {half * 0.3, wide * 0.46},
                new double[] {-half * 0.08, wide}, new double[] {-half * 0.42, wide * 0.56}, new double[] {-half * 0.6, wide * 0.68},
                new double[] {-half, -wide * 0.08}, new double[] {-half * 0.55, -wide * 0.54}, new double[] {-half * 0.34, -wide * 0.42},
                new double[] {half * 0.06, -wide * 0.96}, new double[] {half * 0.4, -wide * 0.6}, new double[] {half * 0.6, -wide * 0.68});
    }

    /** A gust blown outward {@code aside} of the middle: a head that curls over by {@code bend} and a tail drawn out behind it. */
    private static void gust(Graphics2D g2, double ahead, double aside, double bend, Color color) {
        Path2D.Double gust = new Path2D.Double();
        double tail = ahead - 1.2;
        double head = 0.16;
        gust.moveTo(tail, bend * 0.3);
        gust.curveTo(ahead - 0.5, bend * 0.1 - head * Math.signum(bend) * 0.5, ahead + 0.05, bend * 0.1, ahead + 0.02, bend * 1.1);
        gust.curveTo(ahead, bend * 1.7, ahead - 0.34, bend * 1.65, ahead - 0.3, bend * 1.15);
        gust.curveTo(ahead - 0.22, bend * 1.35, ahead - 0.14, bend * 1.2, ahead - 0.16, bend * 0.95);
        gust.curveTo(ahead - 0.2, bend * 0.6, ahead - 0.6, bend * 0.75, tail, bend * 0.3);
        gust.closePath();
        gust.transform(AffineTransform.getTranslateInstance(0, aside));
        fill(g2, gust, color);
    }

    private static Path2D.Double run() {
        Path2D.Double run = new Path2D.Double();
        run.moveTo(-0.3, 0.72);
        run.quadTo(0.16, 0.4, 0.16, -0.14);
        run.lineTo(-0.1, -0.14);
        run.quadTo(-0.06, 0.34, -0.3, 0.72);
        run.closePath();
        return run;
    }

    /** A wisp that winds once each way, broad in its middle and sharp at both ends. */
    private static Path2D.Double wisp(double down) {
        Path2D.Double wisp = new Path2D.Double();
        for (int i = 0; i <= WISP_STEPS * 2; i++) {
            boolean there = i <= WISP_STEPS;
            double t = (double) (there ? i : WISP_STEPS * 2 - i) / WISP_STEPS;
            double half = WISP_WIDE * Math.sin(Math.PI * t) * (there ? -1 : 1);
            double slope = Math.cos(Math.TAU * t) * WISP_WINDS;
            double across = Math.hypot(1, slope);
            FlatShapes.to(wisp, (t * 2 - 1) * WISP_LONG - slope / across * half, down - WISP_WIND * Math.sin(Math.TAU * t) + half / across);
        }
        wisp.closePath();
        return wisp;
    }

    private static void splinter(Graphics2D g2, double aside, double half, double wide, Color lit, Color plain) {
        double[] tip = {half, aside};
        double[] foot = {-half, aside};
        fill(g2, FlatShapes.polygon(tip, new double[] {half * 0.2, aside - wide}, foot), lit);
        fill(g2, FlatShapes.polygon(tip, new double[] {half * 0.2, aside + wide}, foot), plain);
    }
}
