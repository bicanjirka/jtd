package td.ui.place;

import td.board.Landmark;
import td.ui.paint.ColorAlpha;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.util.function.DoubleBinaryOperator;

/**
 * The water of a river as it runs down the board: long bands of light and shade that glide with it, faster in its middle than along its
 * banks. A band is as broad as the open water lets it be, so it thins out before a bridge or a stone and comes out again behind it.
 */
final class RiverRun {

    private static final Color LIGHT = new Color(0x3A5C60);
    private static final Color SHADE = new Color(0x0C1617);
    /** The lines the bands keep to: each its share of the way from the cliff to the bank, and its cells a second. */
    private static final double[][] LINES = {{0.3, 0.34}, {0.46, 0.5}, {0.6, 0.58}, {0.74, 0.48}, {0.88, 0.32}};
    /** How many bands lie on one line down the board. */
    private static final int BANDS = 7;
    /** How many of a line's bands there are to one of shade. */
    private static final int SHADED = 3;
    private static final int TURNS = 7;
    /** In cells: the broadest half of a band, and how finely the open water beside a line is known. */
    private static final double BROADEST = 0.05;
    private static final double STEP = 0.05;
    private static final double SIDESTEP = 0.01;

    private final double tall;
    /** For each line, {@link #STEP} by {@code STEP} down the board: how far across it runs, and how broad half a band may be there. */
    private final double[][] across = new double[LINES.length][];
    private final double[][] room = new double[LINES.length][];

    /** What moves on {@code river}, whose water is seen where it is {@code open}; {@code along} tells how far across a share of it lies at some {@code y}. */
    RiverRun(Landmark river, Area open, DoubleBinaryOperator along) {
        this.tall = river.tall();
        int steps = (int) Math.round(this.tall / STEP) + 1;
        for (int line = 0; line < LINES.length; line++) {
            this.across[line] = new double[steps];
            double[] free = new double[steps];
            for (int i = 0; i < steps; i++) {
                double y = i * STEP;
                double x = along.applyAsDouble(y, LINES[line][0]) + 0.05 * Math.sin(y * 2.1 + line);
                this.across[line][i] = x;
                free[i] = free(open, x, y);
            }
            this.room[line] = eased(free);
        }
    }

    /** How far to both sides of {@code x, y} the water is {@code open}, up to the breadth of a band. */
    private static double free(Area open, double x, double y) {
        double free = 0;
        while (free < BROADEST && open.contains(x - free, y) && open.contains(x + free, y)) {
            free += SIDESTEP;
        }
        return Math.min(free, BROADEST);
    }

    /** {@code free} without a sudden end: it narrows over some steps toward what blocks the water. */
    private static double[] eased(double[] free) {
        double[] eased = new double[free.length];
        int reach = 4;
        for (int i = 0; i < free.length; i++) {
            double least = free[i];
            for (int off = 1; off <= reach; off++) {
                double near = Math.min(free[Math.max(0, i - off)], free[Math.min(free.length - 1, i + off)]);
                least = Math.min(least, near + BROADEST * off / reach);
            }
            eased[i] = least;
        }
        return eased;
    }

    /** Paints it after {@code seconds}, as strongly as the place has {@code life}; {@code g} draws in cells. */
    void paint(Graphics2D g, double seconds, double life) {
        for (int line = 0; line < LINES.length; line++) {
            double way = this.tall + 2;
            for (int band = 0; band < BANDS; band++) {
                int seed = line * BANDS + band;
                double at = HiveTimes.wrapped((band + 0.7 * Noise.of(seed, 881)) / BANDS + seconds * LINES[line][1] / way) * way - 1;
                boolean shaded = seed % SHADED == 0;
                g.setColor(ColorAlpha.faded(shaded ? SHADE : LIGHT, life * (shaded ? 0.6 : 0.35 + 0.35 * Noise.of(seed, 882))));
                this.band(g, line, at, 0.4 + 0.5 * Noise.of(seed, 883), 0.5 + 0.5 * Noise.of(seed, 884));
            }
        }
    }

    /** One band on {@code line} round {@code middle} down the board, {@code half} its length to both ends, {@code broad} as a share of the broadest. */
    private void band(Graphics2D g, int line, double middle, double half, double broad) {
        double[][] rim = new double[2 * TURNS][];
        double widest = 0;
        for (int i = 0; i <= TURNS; i++) {
            double along = (double) i / TURNS;
            double y = Math.clamp(middle + half * (2 * along - 1), 0, this.tall);
            double x = at(this.across[line], y);
            double wide = Math.min(BROADEST * broad * Math.sin(Math.PI * along), at(this.room[line], y));
            widest = Math.max(widest, wide);
            rim[i] = new double[] {x + wide, y};
            if (i > 0 && i < TURNS) {
                rim[2 * TURNS - i] = new double[] {x - wide, y};
            }
        }
        if (widest > SIDESTEP / 2) {
            g.fill(FlatShapes.smooth(rim));
        }
    }

    /** What {@code row} holds at {@code y}, between its two nearest steps. */
    private static double at(double[] row, double y) {
        double step = Math.min(y / STEP, row.length - 1.001);
        int i = (int) step;
        return row[i] + (row[i + 1] - row[i]) * (step - i);
    }
}
