package td.ui.enemy;

import td.ui.render.LandslideLandDraw;
import td.ui.render.LandslideLandDraw.Rise;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.util.Arrays;

/** Paints the land the Landslide raises as a map shows land: a flat step of it for each height it passes. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LandslideLandArt {

    /** The heights it steps at, lowest first, and what each step is filled with. */
    private static final double[] STEPS = {0.12, 0.34, 0.6, 0.86};
    private static final Color[] FILLS = {new Color(0x1C2C22), new Color(0x2A402A), new Color(0x3E562F), new Color(0x5C7639)};
    private static final Color LINE = new Color(0x9CC46A);
    private static final double FILL_ALPHA = 0.46;
    private static final double LINE_ALPHA = 0.5;
    private static final Stroke EDGE = new BasicStroke(1.1f);
    /** How far apart its height is taken, in cells. */
    private static final double APART_CELLS = 0.36;

    private LandslideLandArt() {
    }

    static void paint(Graphics2D g2, LandslideLandDraw land) {
        if (land.rises().isEmpty()) {
            return;
        }
        Heights heights = Heights.of(land);
        Stroke before = g2.getStroke();
        g2.setStroke(EDGE);
        for (int i = 0; i < STEPS.length; i++) {
            Path2D.Double step = heights.above(STEPS[i]);
            g2.setColor(EnemyEffects.faded(FILLS[i], FILL_ALPHA));
            g2.fill(step);
            g2.setColor(EnemyEffects.faded(LINE, LINE_ALPHA * (0.35 + 0.65 * i / (STEPS.length - 1))));
            g2.draw(step);
        }
        g2.setStroke(before);
    }

    /**
     * How high the land is at even points {@code apart} from one another, the first at ({@code x, y}), row by row of
     * {@code across}. Nothing is raised at its rim.
     */
    private record Heights(double x, double y, double apart, int across, double[] high) {

        static Heights of(LandslideLandDraw land) {
            double apart = APART_CELLS * land.cell();
            double left = Double.MAX_VALUE;
            double top = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            double bottom = -Double.MAX_VALUE;
            for (Rise rise : land.rises()) {
                left = Math.min(left, rise.x() - rise.reach());
                top = Math.min(top, rise.y() - rise.reach());
                right = Math.max(right, rise.x() + rise.reach());
                bottom = Math.max(bottom, rise.y() + rise.reach());
            }
            // The points stay where they are on the board as the land moves, or its edges would shimmer.
            double x = (Math.floor(left / apart) - 1) * apart;
            double y = (Math.floor(top / apart) - 1) * apart;
            int across = (int) Math.ceil((right - x) / apart) + 2;
            int down = (int) Math.ceil((bottom - y) / apart) + 2;
            double[] high = new double[across * down];
            for (int i = 0; i < high.length; i++) {
                double px = x + i % across * apart;
                double py = y + i / across * apart;
                double h = 0;
                for (Rise rise : land.rises()) {
                    double dx = (px - rise.x()) / rise.reach();
                    double dy = (py - rise.y()) / rise.reach() * 1.2;
                    double in = 1 - dx * dx - dy * dy;
                    if (in > 0) {
                        h += in * Math.sqrt(in) * rise.height();
                    }
                }
                high[i] = h == 0 ? 0 : h * ground(px / land.cell(), py / land.cell());
            }
            return new Heights(x, y, apart, across, high);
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
