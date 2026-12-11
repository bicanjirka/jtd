package td.ui.enemy;

import td.ui.paint.Easing;
import td.ui.paint.KeptPictures;
import td.ui.paint.Noise;
import td.ui.paint.StillPicture;
import td.ui.render.LandslideLandDraw;
import td.ui.render.LandslideLandDraw.Rise;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;

/**
 * Paints the land the Landslide raises as a map shows land: a flat step of it for each height it passes. The hills are
 * the board's own, always in the same places: a body near one raises it, and it sinks once none is.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LandslideLandArt {

    /** The heights it steps at, lowest first, and what each step is filled with. */
    private static final double[] STEPS = {0.12, 0.34, 0.6, 0.86, 1.14};
    private static final Color[] FILLS = {new Color(0x1C2C22), new Color(0x2A402A), new Color(0x3E562F), new Color(0x5C7639), new Color(0x7C9448)};
    private static final Color LINE = new Color(0x9CC46A);
    private static final double FILL_ALPHA = 0.46;
    private static final double LINE_ALPHA = 0.36;
    private static final float EDGE_CELLS = 0.03125f;
    /** How far apart its height is taken, in cells. */
    private static final double APART_CELLS = 0.42;
    /** How far apart the hills stand, how far off its place one may be, and how wide and high the least and the greatest are. */
    private static final double HILLS_CELLS = 1.15;
    private static final double ASTRAY_CELLS = 0.38;
    private static final double[] HILL_WIDE = {1.15, 1.6};
    private static final double[] HILL_HIGH = {0.5, 1.05};
    /** How much of the way out from a body a hill is raised whole. */
    private static final double WHOLE = 0.3;
    private static final double HIGHEST = 1.5;

    private static final KeptPictures.Part<StillPicture> KEPT = KeptPictures.Part.of(_ -> new StillPicture());

    private LandslideLandArt() {
    }

    static void paint(Graphics2D g2, LandslideLandDraw land, int scale) {
        if (land.rises().isEmpty()) {
            return;
        }
        Rectangle2D board = new Rectangle2D.Double(0, 0, land.width(), land.height());
        KeptPictures.current().part(KEPT).paint(g2, land, board, g -> draw(g, land, scale));
    }

    private static void draw(Graphics2D g2, LandslideLandDraw land, int scale) {
        Heights heights = Heights.of(land, scale);
        Stroke before = g2.getStroke();
        g2.setStroke(new BasicStroke(EDGE_CELLS * scale, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL));
        Path2D.Double lines = new Path2D.Double();
        for (int i = 0; i < STEPS.length; i++) {
            Path2D.Double step = heights.above(STEPS[i]);
            g2.setColor(EnemyEffects.faded(FILLS[i], FILL_ALPHA));
            g2.fill(step);
            lines.append(step, false);
        }
        g2.setColor(EnemyEffects.faded(LINE, LINE_ALPHA));
        g2.draw(lines);
        g2.setStroke(before);
    }

    /**
     * How high the land is at even points {@code apart} from one another, the first at ({@code x, y}), row by row of
     * {@code across}. Nothing is raised at its rim.
     */
    private record Heights(double x, double y, double apart, int across, double[] high) {

        static Heights of(LandslideLandDraw land, int scale) {
            double apart = APART_CELLS * scale;
            double spills = HILL_WIDE[1] * scale;
            double left = Double.MAX_VALUE;
            double top = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            double bottom = -Double.MAX_VALUE;
            for (Rise rise : land.rises()) {
                left = Math.min(left, rise.x() - rise.reach() - spills);
                top = Math.min(top, rise.y() - rise.reach() - spills);
                right = Math.max(right, rise.x() + rise.reach() + spills);
                bottom = Math.max(bottom, rise.y() + rise.reach() + spills);
            }
            left = Math.max(left, 0);
            top = Math.max(top, 0);
            right = Math.min(right, land.width());
            bottom = Math.min(bottom, land.height());
            // The points stay where they are on the board as the land moves, or its edges would shimmer.
            double x = (Math.floor(left / apart) - 1) * apart;
            double y = (Math.floor(top / apart) - 1) * apart;
            int across = (int) Math.ceil((right - x) / apart) + 3;
            int down = (int) Math.ceil((bottom - y) / apart) + 3;
            Heights heights = new Heights(x, y, apart, across, new double[across * down]);
            double hills = HILLS_CELLS * scale;
            for (int j = (int) Math.floor((y - spills) / hills); j * hills < y + down * apart + spills; j++) {
                for (int i = (int) Math.floor((x - spills) / hills); i * hills < x + across * apart + spills; i++) {
                    heights.raise(land, i, j, scale);
                }
            }
            for (int i = 0; i < heights.high.length; i++) {
                if (heights.high[i] > 0) {
                    heights.high[i] *= ground((x + i % across * apart) / scale, (y + i / across * apart) / scale);
                }
            }
            return heights;
        }

        /** Adds the board's hill number {@code i, j}, as high as the bodies near it raise it. */
        private void raise(LandslideLandDraw land, int i, int j, int cell) {
            int seed = i * 53 + j * 197;
            double hx = (i * HILLS_CELLS + (Noise.of(seed) - 0.5) * 2 * ASTRAY_CELLS) * cell;
            double hy = (j * HILLS_CELLS + (Noise.of(seed + 1) - 0.5) * 2 * ASTRAY_CELLS) * cell;
            double raised = 0;
            for (Rise rise : land.rises()) {
                raised += rise.height() * (1 - Easing.inOut(WHOLE, 1, Math.hypot(hx - rise.x(), hy - rise.y()) / rise.reach()));
            }
            if (raised <= 0) {
                return;
            }
            double wide = cell * (HILL_WIDE[0] + (HILL_WIDE[1] - HILL_WIDE[0]) * Noise.of(seed + 2));
            double tall = Math.min(HIGHEST, raised) * (HILL_HIGH[0] + (HILL_HIGH[1] - HILL_HIGH[0]) * Noise.of(seed + 3));
            int down = this.high.length / this.across;
            for (int row = Math.max(1, (int) ((hy - wide - this.y) / this.apart)); row < Math.min(down - 1, (hy + wide - this.y) / this.apart + 1); row++) {
                for (int at = Math.max(1, (int) ((hx - wide - this.x) / this.apart)); at < Math.min(this.across - 1, (hx + wide - this.x) / this.apart + 1); at++) {
                    double px = this.x + at * this.apart;
                    double py = this.y + row * this.apart;
                    double in = 1 - ((px - hx) * (px - hx) + (py - hy) * (py - hy)) / (wide * wide);
                    if (in > 0) {
                        this.high[row * this.across + at] += in * in * tall;
                    }
                }
            }
        }

        /** How readily the ground itself rises at a place on the board. */
        private static double ground(double x, double y) {
            return 1 + 0.2 * Math.sin(x * 1.9 + 1.6 * Math.sin(y * 1.3)) + 0.14 * Math.sin(y * 2.7 - x * 1.1);
        }

        /** Everything higher than {@code level}, as closed outlines. */
        Path2D.Double above(double level) {
            int[] next = new int[this.high.length * 2];
            Arrays.fill(next, -1);
            int[] corners = {0, 1, this.across + 1, this.across};
            int[] sides = new int[corners.length];
            for (int at = 0; at + this.across + 1 < this.high.length; at++) {
                if (at % this.across == this.across - 1) {
                    continue;
                }
                sides[0] = 2 * at;
                sides[1] = 2 * (at + 1) + 1;
                sides[2] = 2 * (at + this.across);
                sides[3] = 2 * at + 1;
                for (int k = 0; k < corners.length; k++) {
                    if (this.high[at + corners[k]] > level && this.high[at + corners[(k + 1) % 4]] <= level) {
                        next[sides[k]] = sides[comesBack(at, corners, k, level)];
                    }
                }
            }
            Path2D.Double outlines = new Path2D.Double(Path2D.WIND_EVEN_ODD);
            for (int i = 0; i < next.length; i++) {
                for (int side = i; next[side] >= 0;) {
                    if (side == i) {
                        outlines.moveTo(this.crossingX(side, level), this.crossingY(side, level));
                    } else {
                        outlines.lineTo(this.crossingX(side, level), this.crossingY(side, level));
                    }
                    int to = next[side];
                    next[side] = -1;
                    side = to;
                    if (next[side] < 0) {
                        outlines.closePath();
                    }
                }
            }
            return outlines;
        }

        /** Going round the square at {@code at} from its side {@code from}, the first side the land rises over again. */
        private int comesBack(int at, int[] corners, int from, double level) {
            int k = (from + 1) % corners.length;
            while (this.high[at + corners[k]] > level || this.high[at + corners[(k + 1) % 4]] <= level) {
                k = (k + 1) % corners.length;
            }
            return k;
        }

        private double crossingX(int side, double level) {
            int from = side / 2;
            return this.x + (from % this.across + (side % 2 == 0 ? this.part(from, from + 1, level) : 0)) * this.apart;
        }

        private double crossingY(int side, double level) {
            int from = side / 2;
            return this.y + (from / this.across + (side % 2 == 0 ? 0 : this.part(from, from + this.across, level))) * this.apart;
        }

        private double part(int from, int to, double level) {
            return (level - this.high[from]) / (this.high[to] - this.high[from]);
        }
    }
}
