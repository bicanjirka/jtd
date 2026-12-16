package td.ui.paint;

import java.awt.geom.Path2D;
import java.util.Arrays;

/**
 * How high something is at even points {@code apart} from one another, the first at {@code (x, y)}, in {@code down} rows
 * of {@code across}; between two points it runs straight. The points at its rim must stay lower than any level asked for.
 */
public final class HeightField {

    /** The four points of a square, going round it, as steps right and down from its first. */
    private static final int CORNERS = 4;

    private final double x;
    private final double y;
    private final double apart;
    private final int across;
    private final int down;
    private final float[] high;

    /** A field that is nowhere higher than nothing. */
    public HeightField(double x, double y, double apart, int across, int down) {
        this.x = x;
        this.y = y;
        this.apart = apart;
        this.across = across;
        this.down = down;
        this.high = new float[across * down];
    }

    public int across() {
        return this.across;
    }

    public int down() {
        return this.down;
    }

    /** How high the point {@code at} in {@code row} is. */
    public float height(int at, int row) {
        return this.high[row * this.across + at];
    }

    /** Makes the point {@code at} in {@code row} {@code height} high. */
    public void set(int at, int row, float height) {
        this.high[row * this.across + at] = height;
    }

    /** Everything higher than {@code level}, as closed outlines. */
    public Path2D.Double above(double level) {
        // Each side of a square is numbered by the point it starts at: twice that the one across, one more the one down.
        int[] next = new int[this.high.length * 2];
        Arrays.fill(next, -1);
        int[] corners = {0, 1, this.across + 1, this.across};
        int[] sides = new int[CORNERS];
        for (int row = 0; row < this.down - 1; row++) {
            for (int at = row * this.across; at < (row + 1) * this.across - 1; at++) {
                boolean first = this.high[at] > level;
                if (this.high[at + 1] > level == first && this.high[at + this.across] > level == first
                        && this.high[at + this.across + 1] > level == first) {
                    continue;
                }
                sides[0] = 2 * at;
                sides[1] = 2 * (at + 1) + 1;
                sides[2] = 2 * (at + this.across);
                sides[3] = 2 * at + 1;
                for (int k = 0; k < CORNERS; k++) {
                    if (this.high[at + corners[k]] > level && this.high[at + corners[(k + 1) % CORNERS]] <= level) {
                        next[sides[k]] = sides[this.comesBack(at, corners, k, level)];
                    }
                }
            }
        }
        return this.joined(next, level);
    }

    /** Going round the square at {@code at} from its side {@code from}, the first side the height rises over again. */
    private int comesBack(int at, int[] corners, int from, double level) {
        int k = (from + 1) % CORNERS;
        while (this.high[at + corners[k]] > level || this.high[at + corners[(k + 1) % CORNERS]] <= level) {
            k = (k + 1) % CORNERS;
        }
        return k;
    }

    /** The outlines that run from each side to the one {@code next} names for it. */
    private Path2D.Double joined(int[] next, double level) {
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

    private double crossingX(int side, double level) {
        int from = side / 2;
        return this.x + (from % this.across + (side % 2 == 0 ? this.part(from, from + 1, level) : 0)) * this.apart;
    }

    private double crossingY(int side, double level) {
        int from = side / 2;
        return this.y + (from / this.across + (side % 2 == 0 ? 0 : this.part(from, from + this.across, level))) * this.apart;
    }

    /** How far from the point {@code from} to the point {@code to} the level lies. */
    private double part(int from, int to, double level) {
        return (level - this.high[from]) / (this.high[to] - this.high[from]);
    }
}
