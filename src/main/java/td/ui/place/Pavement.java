package td.ui.place;

import td.path.Vec2;
import td.ui.paint.Noise;

import java.awt.Color;
import java.awt.Shape;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * The city's paving: broad stones, three across, in courses none of which is quite straight, lighter where most feet go: the tone
 * between the stones, those of the stones in the middle and those of the outer ones.
 */
record Pavement(Color mortar, List<Color> stones, List<Color> outer) {

    /** On the ground, which the level's light brightens. */
    static final Pavement LAID = new Pavement(new Color(0x1E160E), List.of(new Color(0x32291F), new Color(0x382E23), new Color(0x3B3126)),
            List.of(new Color(0x2B231A), new Color(0x31281E), new Color(0x362D23)));
    /** On what stands, which is seen in its own tones. */
    static final Pavement BUILT = new Pavement(new Color(0x322619), List.of(new Color(0x43362A), new Color(0x483B2D), new Color(0x4B3E2F)),
            List.of(new Color(0x3C3125), new Color(0x413529), new Color(0x45392C)));
    /** In cells: how far apart courses lie, and how far the outer stones reach from the middle. */
    private static final double COURSE = 0.27;
    private static final double REACH = 0.4;
    private static final double GAP = 0.012;

    /** Lays it along {@code road} as far as {@code to}, whole where {@code kept} tells 1 of a spot along it and gone where it tells 0. */
    void lay(LaidPieces relief, Ribbon road, double from, double to, DoubleUnaryOperator kept) {
        int courses = (int) Math.round((to - from) / COURSE);
        double[] ends = new double[courses + 1];
        for (int i = 0; i <= courses; i++) {
            ends[i] = from + (i + 0.3 * (Noise.of(i, 801) - 0.5)) * COURSE;
        }
        for (int i = 0; i < courses; i++) {
            double west = -0.14 + 0.14 * (Noise.of(i, 802) - 0.5);
            double east = 0.14 + 0.14 * (Noise.of(i, 803) - 0.5);
            double[] seams = {-REACH + 0.07 * Noise.of(i, 804), west, east, REACH - 0.07 * Noise.of(i, 805)};
            for (int stone = 0; stone < 3; stone++) {
                boolean isOuter = stone != 1;
                double holds = kept.applyAsDouble(ends[i]) + (isOuter ? -0.08 : 0.04);
                if (Noise.of(i, 806 + stone) > holds) {
                    continue;
                }
                double tone = 0.7 * Ribbon.wander(ends[i] + stone * 0.7, 1.4, 810) + 0.3 * Noise.of(i, 811 + stone);
                List<Color> tones = isOuter ? this.outer : this.stones;
                relief.lay(stone(road, ends[i] + GAP, ends[i + 1] - GAP, seams[stone] + GAP, seams[stone + 1] - GAP, i * 3 + stone), tones.get(Math.clamp((int) (tone * 3.6 - 0.3), 0, 2)));
            }
        }
    }

    /** One stone between two courses and two seams, its corners worn off. */
    private static Shape stone(Ribbon road, double from, double to, double left, double right, int seed) {
        double[][] square = {{from, left}, {to, left}, {to, right}, {from, right}};
        double[] corners = new double[16];
        for (int i = 0; i < 4; i++) {
            double[] at = square[i];
            double[] before = square[(i + 3) % 4];
            double[] after = square[(i + 1) % 4];
            double worn = 0.05 + 0.13 * Noise.of(seed, i + 820);
            Vec2 in = road.at(at[0] + (before[0] - at[0]) * worn, at[1] + (before[1] - at[1]) * worn);
            Vec2 out = road.at(at[0] + (after[0] - at[0]) * worn, at[1] + (after[1] - at[1]) * worn);
            corners[4 * i] = in.x();
            corners[4 * i + 1] = in.y();
            corners[4 * i + 2] = out.x();
            corners[4 * i + 3] = out.y();
        }
        return LaidPieces.outline(corners);
    }
}
