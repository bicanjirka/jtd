package td.ui.tower;

import td.ui.paint.FlatShapes;

import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/**
 * The ground over a blast's core broken into a few plates of very different size, no crack of them all through one place.
 * Each plate is what lies nearest its own middle, the stronger the middle the more.
 */
final class BrokenGround {

    private static final int PLATES = 7;
    private static final double GOLDEN_ANGLE = 2.39996;
    private static final int RIM_POINTS = 36;
    /** How much stronger than another a plate's middle may be, as a share of the core's area. */
    private static final double STRONGER = 0.5;

    /** How far the middle of the breaking lies off the core's, as a share of the core. */
    private static final double ASIDE = 0.4;

    private BrokenGround() {
    }

    /** The plates of {@code b}'s ground out to {@code out} cells, with cracks {@code gap} wide between them. */
    static List<Path2D.Double> plates(ShellBlast b, double out, double gap) {
        double[][] middles = new double[PLATES][];
        double from = b.chance(500) * 6;
        double[] aside = BlastShapes.at(from, out * ASIDE);
        for (int i = 0; i < PLATES; i++) {
            double[] at = BlastShapes.at(from + i * GOLDEN_ANGLE + b.between(-0.5, 0.5, i + 501),
                    out * Math.sqrt((i + b.between(0.2, 1, i + 510)) / PLATES));
            middles[i] = new double[] {at[0] + aside[0], at[1] + aside[1]};
        }
        List<Path2D.Double> plates = new ArrayList<>(PLATES);
        for (int i = 0; i < PLATES; i++) {
            List<double[]> plate = new ArrayList<>(RIM_POINTS);
            for (int p = 0; p < RIM_POINTS; p++) {
                plate.add(BlastShapes.at(p * Math.PI * 2 / RIM_POINTS, out));
            }
            for (int other = 0; other < PLATES; other++) {
                if (other != i) {
                    double stronger = (b.chance(i + 520) - b.chance(other + 520)) * STRONGER * out * out;
                    plate = nearer(plate, middles[i], middles[other], stronger, gap);
                }
            }
            if (!plate.isEmpty()) {
                plates.add(FlatShapes.polygon(plate.toArray(double[][]::new)));
            }
        }
        return plates;
    }

    /** What of {@code plate} lies on the {@code own} side of the middle line between the two, half a {@code gap} short of it. */
    private static List<double[]> nearer(List<double[]> plate, double[] own, double[] other, double stronger, double gap) {
        double dx = other[0] - own[0];
        double dy = other[1] - own[1];
        double apart = Math.max(1e-6, Math.hypot(dx, dy));
        double line = (apart * apart + stronger) / (2 * apart) - gap / 2;
        List<double[]> left = new ArrayList<>(plate.size() + 1);
        for (int i = 0; i < plate.size(); i++) {
            double[] here = plate.get(i);
            double[] next = plate.get((i + 1) % plate.size());
            double past = ((here[0] - own[0]) * dx + (here[1] - own[1]) * dy) / apart - line;
            double nextPast = ((next[0] - own[0]) * dx + (next[1] - own[1]) * dy) / apart - line;
            if (past <= 0) {
                left.add(here);
            }
            if (past < 0 != nextPast < 0) {
                double share = past / (past - nextPast);
                left.add(new double[] {here[0] + (next[0] - here[0]) * share, here[1] + (next[1] - here[1]) * share});
            }
        }
        return left;
    }
}
