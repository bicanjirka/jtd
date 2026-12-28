package td.ui.place;

import td.path.Vec2;

import java.util.Arrays;
import java.util.List;

/** How far every spot of a board lies from its roads: a relief asks for it by the ten thousand, so it is measured once. */
final class RoadGaps {

    /** Farther than any relief asks about, how finely gaps are measured, and how far past the board's edge, in cells. */
    private static final double FAR = 1.6;
    private static final double GRAIN = 0.12;
    private static final double BESIDE = 1.5;

    private final double[][] gaps;

    /** Those to {@code roads} on a board {@code wide} by {@code tall} cells. */
    RoadGaps(List<HiveRoads.Road> roads, double wide, double tall) {
        this.gaps = measured(roads, wide, tall);
    }

    /** In cells, how far {@code x, y} is from the nearest road, up to {@link #FAR}. */
    double at(double x, double y) {
        double u = Math.clamp((x + BESIDE) / GRAIN, 0, this.gaps.length - 1.001);
        double v = Math.clamp((y + BESIDE) / GRAIN, 0, this.gaps[0].length - 1.001);
        int i = (int) u;
        int j = (int) v;
        double above = this.gaps[i][j] * (1 - u + i) + this.gaps[i + 1][j] * (u - i);
        double below = this.gaps[i][j + 1] * (1 - u + i) + this.gaps[i + 1][j + 1] * (u - i);
        return above * (1 - v + j) + below * (v - j);
    }

    private static double[][] measured(List<HiveRoads.Road> roads, double wide, double tall) {
        double[][] gaps = new double[(int) ((wide + 2 * BESIDE) / GRAIN) + 2][(int) ((tall + 2 * BESIDE) / GRAIN) + 2];
        for (double[] column : gaps) {
            Arrays.fill(column, FAR * FAR);
        }
        int reach = (int) (FAR / GRAIN);
        for (HiveRoads.Road road : roads) {
            for (Vec2 at : road.line()) {
                int column = (int) Math.round((at.x() + BESIDE) / GRAIN);
                int row = (int) Math.round((at.y() + BESIDE) / GRAIN);
                for (int i = Math.max(0, column - reach); i <= Math.min(gaps.length - 1, column + reach); i++) {
                    for (int j = Math.max(0, row - reach); j <= Math.min(gaps[i].length - 1, row + reach); j++) {
                        gaps[i][j] = Math.min(gaps[i][j], squared(i * GRAIN - BESIDE - at.x(), j * GRAIN - BESIDE - at.y()));
                    }
                }
            }
        }
        for (double[] column : gaps) {
            Arrays.setAll(column, j -> Math.sqrt(column[j]));
        }
        return gaps;
    }

    private static double squared(double dx, double dy) {
        return dx * dx + dy * dy;
    }
}
