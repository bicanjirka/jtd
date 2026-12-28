package td.ui.place;

import td.path.Vec2;
import td.ui.paint.Noise;

import java.awt.Color;

/** What lies on the ground of a road, laid along it between two spots: all of it to the sides, out from under the feet. */
final class RoadThings {

    private static final Color ROOT = new Color(0x2C2114);
    private static final Color ROOT_SHADE = new Color(0x1B130A);
    private static final Color SUNK = new Color(0x32281B);
    private static final Color SUNK_SHADE = new Color(0x1E150C);
    private static final Color ROCK = new Color(0x21201F);
    private static final Color ROCK_LIT = new Color(0x383734);
    private static final Color WAX = new Color(0x4A3718);
    private static final Color POLLEN = new Color(0x4A3A12);

    private RoadThings() {
    }

    /** Roots of the trees beside it, that run in from one side or the other and under. */
    static void roots(LaidPieces wear, Ribbon road, double from, double to, int seed) {
        int i = 0;
        for (double along = from + 0.3; along < to; along += 0.8 + 0.9 * Noise.of(i, seed)) {
            i++;
            int side = Noise.of(i, seed + 1) < 0.5 ? -1 : 1;
            double lean = 0.3 * (Noise.of(i, seed + 2) - 0.5);
            Vec2 a = road.at(along, side * 0.44);
            Vec2 b = road.at(along + lean, side * 0.24);
            Vec2 c = road.at(along + lean * 1.4, side * 0.08);
            StandingPieces.beam(wear, ROOT_SHADE, 0.055, a.x() + 0.01, a.y() + 0.025, b.x() + 0.01, b.y() + 0.025);
            StandingPieces.beam(wear, ROOT, 0.05, a.x(), a.y(), b.x(), b.y());
            StandingPieces.beam(wear, ROOT, 0.026, b.x(), b.y(), c.x(), c.y());
        }
    }

    /** Stones trodden into the earth, flat with it, two or three together. */
    static void stones(LaidPieces wear, Ribbon road, double from, double to, int seed) {
        int i = 0;
        for (double along = from + 0.5; along < to - 0.3; along += 1.2 + 2 * Noise.of(i, seed)) {
            i++;
            int side = Noise.of(i, seed + 1) < 0.5 ? -1 : 1;
            for (int stone = 0; stone < 2 + i % 2; stone++) {
                Vec2 at = road.at(along + (0.12 + 0.09 * Noise.of(i, seed + 8)) * stone, side * (0.14 + 0.18 * Noise.of(i, seed + 2 + stone)));
                double wide = 0.045 + 0.045 * Noise.of(i, seed + 5 + stone);
                wear.lay(SoftShapes.mass(at.x() + 0.008, at.y() + 0.018, wide, wide * 0.7, 0.16, seed + i * 3 + stone), SUNK_SHADE);
                wear.lay(SoftShapes.mass(at.x(), at.y(), wide, wide * 0.7, 0.16, seed + i * 3 + stone), SUNK);
            }
        }
    }

    /** Where most feet have gone, a little lighter than the rest: long and broad, one after the other. */
    static void trodden(LaidPieces wear, Ribbon road, double from, double to, Color tone, int seed) {
        int i = 0;
        for (double along = from + 0.4; along < to - 1; along += 1.8 + 1.6 * Noise.of(i, seed)) {
            i++;
            wear.lay(road.mark(along, along + 1.2 + 0.8 * Noise.of(i, seed + 1), 0.08 * (Noise.of(i, seed + 2) - 0.5), 0.2 + 0.08 * Noise.of(i, seed + 3)), tone);
        }
    }

    /** What bees let fall on the way home: crumbs of wax, and pollen. */
    static void crumbs(LaidPieces wear, Ribbon road, double from, double to, int seed) {
        int many = (int) ((to - from) * 9);
        for (int i = 0; i < many; i++) {
            Vec2 at = road.at(from + (to - from) * (i + Noise.of(i, seed)) / many, 0.62 * (Noise.of(i, seed + 1) - 0.5));
            double wide = 0.018 + 0.035 * Noise.of(i, seed + 2);
            wear.lay(SoftShapes.oval(at.x(), at.y(), wide, wide * 0.8), i % 3 == 0 ? POLLEN : WAX);
        }
    }

    /** Rock come down over the whole of a cell round {@code x, y}: nobody gets by, and nothing can be built on it. */
    static void fallenRock(LaidPieces relief, double x, double y) {
        double[][] rocks = {{-0.27, -0.26, 0.23}, {0.22, -0.3, 0.2}, {0.0, -0.12, 0.13}, {0.43, -0.12, 0.12}, {-0.38, 0.1, 0.17}, {0.3, 0.1, 0.24}, {-0.1, 0.16, 0.22}, {0.44, 0.32, 0.1}, {-0.42, 0.34, 0.11}};
        for (int i = 0; i < rocks.length; i++) {
            double[] at = rocks[i];
            relief.lay(SoftShapes.mass(x + at[0] + at[2] * 0.3, y + at[1] + at[2] * 0.42, at[2] * 1.1, at[2] * 0.7, 0.1, i), StandingPieces.CAST);
            relief.cut(ROCK, RoadBars.stone(x + at[0], y + at[1], at[2], 880 + i));
            relief.cut(ROCK_LIT, RoadBars.stone(x + at[0] - at[2] * 0.14, y + at[1] - at[2] * 0.24, at[2] * 0.66, 890 + i));
        }
    }

    /** Broken rock, small and sharp, along both sides of it. */
    static void gravel(LaidPieces wear, Ribbon road, double from, double to, int seed) {
        int many = (int) ((to - from) * 7);
        for (int i = 0; i < many; i++) {
            double aside = (Noise.of(i, seed) < 0.5 ? -1 : 1) * (0.2 + 0.24 * Noise.of(i, seed + 1));
            Vec2 at = road.at(from + (to - from) * (i + Noise.of(i, seed + 2)) / many, aside);
            wear.lay(FieldThings.slab(0.035 + 0.06 * Noise.of(i, seed + 3) * Noise.of(i, seed + 4) * 2, seed + i), at.x(), at.y());
        }
    }
}
