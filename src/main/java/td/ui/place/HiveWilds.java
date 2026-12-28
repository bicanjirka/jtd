package td.ui.place;

import td.ui.paint.Noise;

import java.awt.Color;

/** What grew or rose by itself: the spruces of the forest, the peaks along the far edge, and beyond the edge more of both. */
final class HiveWilds {

    private static final Color NEEDLES_LIT = new Color(0x2D3A22);
    private static final Color NEEDLES = new Color(0x1E2B17);
    private static final Color NEEDLES_DARK = new Color(0x111D0D);
    private static final Color TRUNK = new Color(0x1D140D);
    private static final Color STONE_CAP = new Color(0x4D4A43);
    private static final Color STONE_LIT = new Color(0x3F3A32);
    private static final Color STONE = new Color(0x2B2520);
    private static final Color STONE_DARK = new Color(0x1B1511);
    private static final Color FAR_LIT = new Color(0x28221E);
    private static final Color FAR = new Color(0x1D1815);
    private static final Color FAR_WOOD = new Color(0x141A10);
    /** How high a tree is over free ground, which it must not hide, and over any other. */
    private static final double LOW = 0.86;
    private static final double TALL = 1.24;
    private static final int TIERS = 4;
    /** How high over the board's edge what lies beyond it begins: past the line that parts the two. */
    private static final double BEYOND = -0.045;
    /** How far apart far trees stand, and how high the lower and the higher ones are. */
    private static final double FAR_APART = 0.3;

    private HiveWilds() {
    }

    /** A spruce, {@code low} where it stands before free ground. */
    static StandingPieces tree(int seed, boolean low) {
        StandingPieces tree = new StandingPieces();
        double foot = -0.1;
        double tall = (low ? LOW : TALL) * (1 + 0.03 * (seed % 3 - 1));
        double wide = low ? 0.33 : 0.39;
        tree.castRound(0.14, foot, 0.4, 0.15);
        LaidPieces front = tree.front();
        front.cut(TRUNK, -0.06, foot + 0.03, -0.05, foot - 0.2, 0.06, foot - 0.2, 0.07, foot + 0.03);
        for (int i = 0; i < TIERS; i++) {
            double share = (double) i / TIERS;
            double edge = foot - 0.08 - tall * share * 0.86;
            double top = i == TIERS - 1 ? foot - tall : edge - tall * 0.42;
            double reach = wide * (1 - 0.72 * share);
            double lean = 0.02 * ((seed + i) % 2 * 2 - 1);
            front.cut(NEEDLES, lean, top, lean + reach, edge - 0.03, lean + reach * 0.42, edge + 0.045, lean, edge + 0.015, lean - reach * 0.4,
                    edge + 0.05, lean - reach, edge - 0.02);
            front.cut(NEEDLES_DARK, lean, top, lean + reach, edge - 0.03, lean + reach * 0.42, edge + 0.045, lean + 0.05, edge + 0.02);
            front.cut(NEEDLES_LIT, lean, top, lean - reach, edge - 0.02, lean - reach * 0.55, edge + 0.03, lean - reach * 0.18, edge - 0.05);
        }
        return tree;
    }

    /** A massif two cells wide with two summits, the higher one on its left or, {@code turned}, on its right. */
    static StandingPieces peak(boolean turned) {
        StandingPieces peak = new StandingPieces();
        peak.castFlat(-0.85, 0, -0.3, -0.12, 0.9, -0.14, 1.15, -0.05, 0.95, 0.06, -0.6, 0.08);
        LaidPieces front = peak.front();
        if (turned) {
            // The lower summit stands before the higher one.
            front.cut(STONE_LIT, 0.32, -1.8, 0.14, -1.42, 0.04, -1.34, -0.2, -0.8, -0.3, -0.2, 0.3, 0.02, 0.16, -0.5, 0.34, -0.86, 0.22, -1.3);
            front.cut(STONE_CAP, 0.32, -1.8, 0.14, -1.42, 0.13, -1.24, 0.23, -1.38);
            front.cut(STONE_DARK, 0.32, -1.8, 0.22, -1.3, 0.34, -0.86, 0.16, -0.5, 0.3, 0.02, 0.99, -0.03, 0.84, -0.44, 0.68, -0.76, 0.56, -1.22);
            front.cut(STONE, 0.56, -1.22, 0.68, -0.76, 0.84, -0.44, 0.99, -0.03, 0.62, 0.02, 0.66, -0.4, 0.5, -0.74);
            front.cut(STONE_LIT, -0.46, -1.16, -0.6, -0.86, -0.72, -0.56, -0.86, -0.34, -0.99, -0.03, -0.52, 0.04, -0.6, -0.34, -0.42, -0.66);
            front.cut(STONE, -0.46, -1.16, -0.42, -0.66, -0.6, -0.34, -0.52, 0.04, -0.06, 0.05, -0.16, -0.3, -0.24, -0.72);
            front.cut(STONE_DARK, -0.46, -1.16, -0.24, -0.72, -0.16, -0.3, -0.06, 0.05, 0.3, 0.02, 0.12, -0.42, -0.1, -0.74, -0.28, -0.94);
        } else {
            front.cut(STONE_LIT, -0.22, -1.86, -0.36, -1.44, -0.52, -1.2, -0.7, -0.72, -0.86, -0.42, -0.99, -0.03, -0.44, 0.04, -0.52, -0.44, -0.28, -0.8,
                    -0.34, -1.26);
            front.cut(STONE, -0.7, -0.72, -0.86, -0.42, -0.99, -0.03, -0.66, 0.02, -0.7, -0.34);
            front.cut(STONE_CAP, -0.22, -1.86, -0.36, -1.44, -0.38, -1.22, -0.29, -1.4);
            front.cut(STONE_DARK, -0.22, -1.86, -0.34, -1.26, -0.28, -0.8, -0.52, -0.44, -0.44, 0.04, 0.2, 0.05, 0.34, -0.8, 0.12, -1.02, 0.0, -1.38);
            front.cut(STONE, 0.12, -1.02, 0.34, -0.8, 0.2, 0.05, -0.1, 0.05, 0.02, -0.5);
            front.cut(STONE_LIT, 0.5, -1.38, 0.36, -1.04, 0.22, -0.84, 0.1, -0.36, 0.0, 0.05, 0.5, 0.04, 0.42, -0.4, 0.54, -0.74);
            front.cut(STONE_DARK, 0.5, -1.38, 0.54, -0.74, 0.42, -0.4, 0.5, 0.04, 0.99, -0.03, 0.86, -0.42, 0.72, -0.72, 0.62, -1.1);
        }
        return peak;
    }

    /** Peaks far beyond the edge over {@code wide} cells: lower and paler than those on the board, and flat as far things are. */
    static StandingPieces farPeaks(double wide, int seed) {
        StandingPieces far = new StandingPieces();
        double[][] tops = {{0.16, 0.42}, {0.4, 0.68}, {0.62, 0.5}, {0.86, 0.36}};
        for (int i = 0; i < tops.length; i++) {
            double[] at = tops[seed % 2 == 0 ? i : tops.length - 1 - i];
            double x = ((seed % 2 == 0 ? at[0] : 1 - at[0]) - 0.5) * wide;
            double tall = at[1];
            double half = Math.min(tall * 0.95, wide / 2 - Math.abs(x));
            far.front().cut(FAR, x - half, BEYOND, x - half * 0.45, BEYOND - tall * 0.6, x, BEYOND - tall, x + half * 0.5, BEYOND - tall * 0.52, x + half,
                    BEYOND);
            far.front().cut(FAR_LIT, x - half, BEYOND, x - half * 0.45, BEYOND - tall * 0.6, x, BEYOND - tall, x - half * 0.08, BEYOND - tall * 0.5,
                    x - half * 0.3, BEYOND);
        }
        return far;
    }

    /** The tops of the forest beyond the edge over {@code wide} cells. */
    static StandingPieces farTrees(double wide) {
        StandingPieces far = new StandingPieces();
        int trees = (int) Math.round(wide / FAR_APART);
        for (int i = 0; i < trees; i++) {
            double x = (i + 0.2 + 0.6 * Noise.of(i, 741)) * wide / trees - wide / 2;
            double tall = 0.16 + 0.26 * Noise.of(i, 742);
            double half = 0.13 + 0.3 * tall;
            far.front().cut(FAR_WOOD, Math.max(x - half, -wide / 2), BEYOND, x, BEYOND - tall, Math.min(x + half, wide / 2), BEYOND);
        }
        return far;
    }
}
