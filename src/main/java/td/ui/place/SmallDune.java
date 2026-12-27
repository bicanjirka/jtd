package td.ui.place;

import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.util.function.DoubleUnaryOperator;

/** A dune that stands alone, lit and shaded as the long ridges are, and high enough for what crawls under it; no two alike. */
final class SmallDune {

    /** In cells: how far it runs out toward the lane, how far at least and at most away from it, and how far its foot reaches before its crest and behind it. */
    private static final double TO_LANE = 0.68;
    private static final double AWAY = 0.8;
    private static final double FARTHER = 0.6;
    private static final double BEFORE = 0.52;
    private static final double BEHIND = 0.52;
    private static final int STEPS = 40;
    /** Fewer for what others are cut by, in every paint. */
    private static final int OUTLINE_STEPS = 14;

    private final double x;
    private final double y;
    /** 1 as the wind laid it, -1 turned over. */
    private final int side;
    private final double half;
    /** How far its height leans to one horn. */
    private final double lean;
    private final double tall;
    private final Shape slope;
    private final Shape lit;
    private final Shape bright;
    private final Shape shadeFoot;
    private final Shape shade;

    /** The one round {@code x} and {@code y}, from where the lane lies {@code away} behind it: 1 to its left, -1 to its right. */
    SmallDune(double x, double y, int side, int away, int seed) {
        double reach = AWAY + FARTHER * Noise.of(seed, 710);
        this.x = x + away * (reach - TO_LANE) / 2;
        this.y = y;
        this.side = side;
        this.half = (reach + TO_LANE) / 2;
        this.lean = 0.7 * (Noise.of(seed, 711) - 0.5);
        this.tall = 0.75 + 0.35 * Noise.of(seed, 712);
        this.slope = this.band(this::foot);
        this.lit = this.band(along -> crest(along) - 0.6 * this.tall * BEFORE * this.high(along));
        this.bright = this.band(along -> crest(along) - 0.22 * this.tall * BEFORE * this.high(along));
        this.shadeFoot = this.band(along -> crest(along) + BEHIND * this.high(along));
        this.shade = this.band(along -> crest(along) + 0.66 * BEHIND * this.high(along));
    }

    void paint(Graphics2D g) {
        fill(g, this.slope, Dunes.SLOPE);
        fill(g, this.lit, Dunes.LIT);
        fill(g, this.bright, Dunes.BRIGHT);
        fill(g, this.shadeFoot, Dunes.SHADE_FOOT);
        fill(g, this.shade, Dunes.SHADE);
    }

    /** All the ground it covers. */
    Area covered() {
        return new Area(this.between(OUTLINE_STEPS, this::foot, along -> crest(along) + BEHIND * this.high(along)));
    }

    private static void fill(Graphics2D g, Shape shape, Color color) {
        g.setColor(color);
        g.fill(shape);
    }

    /** How high it stands from one horn at -1 to the other at 1: it runs out into the floor at both. */
    private double high(double along) {
        double in = 1 - along * along;
        return Math.pow(in, 1.3) * (1 + this.lean * along);
    }

    private static double crest(double along) {
        return 0.3 - 0.24 * (1 - along * along) + 0.05 * Math.sin(2.6 * along);
    }

    private double foot(double along) {
        return crest(along) - this.tall * BEFORE * this.high(along);
    }

    private Shape band(DoubleUnaryOperator edge) {
        return this.between(STEPS, SmallDune::crest, edge);
    }

    private Shape between(int steps, DoubleUnaryOperator one, DoubleUnaryOperator other) {
        Path2D.Double band = new Path2D.Double();
        for (int i = 0; i <= steps; i++) {
            this.to(band, 2.0 * i / steps - 1, one);
        }
        for (int i = steps; i >= 0; i--) {
            this.to(band, 2.0 * i / steps - 1, other);
        }
        band.closePath();
        return band;
    }

    private void to(Path2D band, double along, DoubleUnaryOperator line) {
        FlatShapes.to(band, this.x + along * this.half, this.y + this.side * line.applyAsDouble(along));
    }
}
