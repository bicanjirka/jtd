package td.ui.place;

import td.board.LandmarkKind;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.geom.Ellipse2D;

/** What bars a road that nobody comes by: the Order's barricade on the forest track, a hurdle, a cart left across the way, and fallen stones. */
final class RoadBars {

    private static final Color WOOD = new Color(0x3B2A1C);
    private static final Color WOOD_LIT = new Color(0x4D3C2B);
    private static final Color WOOD_DARK = new Color(0x28190F);
    private static final Color WHEEL = new Color(0x150E0A);
    private static final Color STONE_LIT = new Color(0x46403A);
    private static final Color STONE = new Color(0x2B2622);

    private RoadBars() {
    }

    static StandingPieces of(LandmarkKind kind, double tall) {
        StandingPieces bar = new StandingPieces();
        switch (kind) {
            case BARRICADE -> {
                barricade(bar, 0.42 - tall);
                barricade(bar, -0.28);
            }
            case HURDLE -> hurdle(bar);
            case CART -> cart(bar);
            case RUBBLE -> rubble(bar);
            case CITY, CHAMBER, POND, VILLAGE_HIVE, HOUSE, PEAK, TREE, BRIDGE, WAX ->
                throw new IllegalArgumentException(kind + " bars no road by standing on it");
        }
        return bar;
    }

    /** Two crossed pairs of stakes and a beam over them. */
    private static void barricade(StandingPieces bar, double foot) {
        bar.castRound(0.06, foot, 0.5, 0.1);
        LaidPieces front = bar.front();
        for (double x : new double[] {-0.29, 0.27}) {
            StandingPieces.beam(front, WOOD_DARK, 0.085, x + 0.16, foot + 0.02, x - 0.14, foot - 0.46);
            StandingPieces.beam(front, WOOD_LIT, 0.085, x - 0.16, foot + 0.02, x + 0.14, foot - 0.46);
        }
        StandingPieces.beam(front, WOOD, 0.12, -0.49, foot - 0.2, 0.49, foot - 0.26);
        StandingPieces.beam(front, WOOD_LIT, 0.04, -0.49, foot - 0.24, 0.49, foot - 0.3);
    }

    /** Woven rails between posts, aslant over the road. */
    private static void hurdle(StandingPieces bar) {
        double[][] posts = {{-0.3, -0.78}, {-0.02, -0.46}, {0.28, -0.12}};
        LaidPieces front = bar.front();
        bar.castFlat(-0.34, -0.76, 0.24, -0.06, 0.4, -0.08, -0.18, -0.78);
        for (double up : new double[] {0.13, 0.27}) {
            StandingPieces.beam(front, WOOD, 0.07, posts[0][0], posts[0][1] - up, posts[2][0], posts[2][1] - up);
            StandingPieces.beam(front, WOOD_LIT, 0.025, posts[0][0], posts[0][1] - up - 0.03, posts[2][0], posts[2][1] - up - 0.03);
        }
        for (double[] post : posts) {
            StandingPieces.beam(front, WOOD_LIT, 0.08, post[0], post[1], post[0], post[1] - 0.38);
            StandingPieces.beam(front, WOOD_DARK, 0.03, post[0] + 0.025, post[1], post[0] + 0.025, post[1] - 0.38);
        }
    }

    private static void cart(StandingPieces bar) {
        bar.castRound(0.04, -0.24, 0.5, 0.14);
        LaidPieces front = bar.front();
        front.cut(WOOD_DARK, -0.4, -0.66, 0.36, -0.66, 0.36, -0.42, -0.4, -0.42);
        front.lay(SoftShapes.mass(-0.12, -0.68, 0.22, 0.14, 0.1, 11), new Color(0x3A3222));
        front.lay(SoftShapes.mass(0.14, -0.64, 0.17, 0.11, 0.1, 12), new Color(0x2C2519));
        front.cut(WOOD, -0.42, -0.58, 0.38, -0.58, 0.34, -0.32, -0.38, -0.32);
        front.cut(WOOD_LIT, -0.42, -0.6, 0.38, -0.6, 0.375, -0.545, -0.415, -0.545);
        StandingPieces.beam(front, WOOD, 0.06, -0.36, -0.38, -0.5, -0.12);
        for (double x : new double[] {-0.2, 0.2}) {
            front.lay(new Ellipse2D.Double(x - 0.14, -0.4, 0.28, 0.28), WHEEL);
            front.lay(new Ellipse2D.Double(x - 0.045, -0.305, 0.09, 0.09), WOOD_LIT);
        }
    }

    /** The corners of a broken stone that reaches {@code reach} round {@code x, y}, no two alike. */
    private static double[] stone(double x, double y, double reach, int seed) {
        double[] corners = new double[14];
        for (int i = 0; i < corners.length; i += 2) {
            double angle = 2 * Math.PI * (i + 1.3 * Noise.of(seed, i)) / corners.length;
            double out = reach * (0.82 + 0.3 * Noise.of(seed, i + 1));
            corners[i] = x + Math.cos(angle) * out;
            corners[i + 1] = y + Math.sin(angle) * out * 0.78;
        }
        return corners;
    }

    private static void rubble(StandingPieces bar) {
        double[][] stones = {{0.02, -0.52, 0.2}, {-0.27, -0.34, 0.2}, {0.28, -0.36, 0.19}, {-0.04, -0.2, 0.23}, {0.33, -0.14, 0.13}, {-0.36, -0.12, 0.12}};
        bar.castRound(0.05, -0.1, 0.5, 0.12);
        for (int i = 0; i < stones.length; i++) {
            double[] at = stones[i];
            bar.front().cut(STONE, stone(at[0], at[1], at[2], i));
            bar.front().cut(STONE_LIT, stone(at[0] - at[2] * 0.12, at[1] - at[2] * 0.22, at[2] * 0.66, i + 20));
        }
    }
}
