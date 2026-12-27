package td.ui.place;

import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Tones;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/**
 * A huge body that winds through a trough between two dunes, seen from above and half sunk in the sand it parts: ringed
 * and without a face. Every part of it passes where its head has been, and it comes from under one small dune and goes
 * under another at the ends of its trough.
 */
final class SandWorm {

    private static final Color SHADE = new Color(0x0E1718);
    private static final Color BANK = new Color(0x2A322C);
    private static final Color BODY = new Color(0x36342A);
    private static final Color BACK = new Color(0x534D3A);
    private static final Color RING = new Color(0x302D25);
    /** What it leans toward while time runs back. */
    private static final Color COLD = new Color(0x4C6B72);
    private static final BasicStroke RING_STROKE = new BasicStroke(0.03f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);
    /** In cells. */
    private static final double LENGTH = 5.0;
    private static final double HALF = 0.22;
    private static final double THINNEST = 0.015;
    private static final int PIECES = 92;
    /** Its head is round and its body nearly straight, so its outline takes a point a piece there and fewer here: each costs where it is cut. */
    private static final int HEAD_PIECES = 8;
    private static final int ALONG_BODY = 4;
    private static final int RINGS_EVERY = 5;
    private static final int FIRST_RING = 8;
    private static final int LAST_RING = PIECES - 6;

    private final double[][] spine = new double[PIECES + 1][];
    private final double[] half = new double[PIECES + 1];

    /** The one in {@code trough}, {@code way} of its way through it, {@code life} of it out of the sand: it is drawn in after its head. */
    SandWorm(Dunes dunes, Dunes.Trough trough, double way, double life) {
        double head = trough.from() + way * (trough.length() + LENGTH);
        for (int i = 0; i <= PIECES; i++) {
            double back = LENGTH * i / PIECES;
            double x = head - back;
            this.spine[i] = new double[] {x, dunes.crawled(trough.ridge(), x)};
            this.half[i] = HALF * shape(back, LENGTH * life) * trough.bare(x);
        }
    }

    /** How thick it is {@code back} from its blunt head, which swells a little behind it: it runs out to a point {@code length} behind. */
    private static double shape(double back, double length) {
        if (back <= -0.02 || back >= length) {
            return 0;
        }
        double swell = (back - 0.35) / 0.3;
        return Math.sqrt(Easing.clamp01((back + 0.02) / 0.24)) * (1 + 0.14 * Math.exp(-swell * swell))
                * Math.pow(Easing.clamp01((length - back) / 2.8), 0.75);
    }

    /** Draws it, {@code turned} by time that runs back, but for what lies {@code under} dunes: those are in the still ground. */
    void paint(Graphics2D g, double turned, List<Area> under) {
        double thickest = 0;
        for (double one : this.half) {
            thickest = Math.max(thickest, one);
        }
        if (thickest < THINNEST) {
            return;
        }
        g.setColor(SHADE);
        bare(g, this.along(-1.5, 2.1), under);
        g.setColor(BANK);
        bare(g, this.along(-1.45, 1.4), under);
        // The sand bows up before the head.
        double bow = 1.38 * this.half[6];
        bare(g, new Ellipse2D.Double(this.spine[5][0] - bow, this.spine[5][1] - bow * 0.94, 2 * bow, 1.9 * bow), under);
        g.setColor(Tones.toward(BODY, COLD, (float) (0.35 * turned)));
        bare(g, this.along(-1, 1), under);
        g.setColor(Tones.toward(BACK, COLD, (float) (0.5 * turned)));
        bare(g, this.along(-0.92, 0.3), under);
        g.setColor(Tones.toward(RING, COLD, (float) (0.25 * turned)));
        for (int i = FIRST_RING; i < LAST_RING; i += RINGS_EVERY) {
            this.ring(g, i, under);
        }
    }

    /** Cut to its shape, for a clip would leave steps along the dunes. */
    private static void bare(Graphics2D g, Shape shape, List<Area> under) {
        Rectangle2D bounds = shape.getBounds2D();
        Shape bare = shape;
        for (Area dune : under) {
            if (dune.intersects(bounds)) {
                Area cut = new Area(bare);
                cut.subtract(dune);
                bare = cut;
            }
        }
        g.fill(bare);
    }

    private void ring(Graphics2D g, int i, List<Area> under) {
        if (this.half[i] > 0.05) {
            double[] top = this.beside(i, -0.95);
            double[] low = this.beside(i, 0.95);
            double[] bent = this.beside(i - 3, 0);
            bare(g, RING_STROKE.createStrokedShape(new QuadCurve2D.Double(top[0], top[1], bent[0], bent[1], low[0], low[1])), under);
        }
    }

    /** What lies between {@code from} and {@code to} half widths beside its spine, below it where positive. */
    private Path2D.Double along(double from, double to) {
        Path2D.Double band = new Path2D.Double(Path2D.WIND_NON_ZERO);
        for (int i = 0; i <= PIECES; i += i < HEAD_PIECES ? 1 : ALONG_BODY) {
            double[] at = this.beside(i, from);
            FlatShapes.to(band, at[0], at[1]);
        }
        for (int i = PIECES; i >= 0; i -= i > HEAD_PIECES ? ALONG_BODY : 1) {
            double[] at = this.beside(i, to);
            band.lineTo(at[0], at[1]);
        }
        band.closePath();
        return band;
    }

    private double[] beside(int i, double share) {
        double[] before = this.spine[Math.max(0, i - 1)];
        double[] after = this.spine[Math.min(PIECES, i + 1)];
        double dx = after[0] - before[0];
        double dy = after[1] - before[1];
        double out = this.half[i] * share / Math.max(1e-6, Math.hypot(dx, dy));
        return new double[] {this.spine[i][0] + dy * out, this.spine[i][1] - dx * out};
    }
}
