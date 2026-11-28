package td.path;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedSet;

/**
 * Which grid cells a pixel-space path's corridor significantly covers, so buildability follows the
 * final geometry. Takes dimensions rather than cells, so it is pure geometry: a polyline in,
 * covered cells out.
 */
public final class PathCoverage {

    public static final double PATH_WIDTH_CELLS = 1.0;
    // A corner cell gets ~94.6% coverage; 0.5 counts it without catching a curve that only
    // clips a cell's corner.
    private static final double COVERAGE_THRESHOLD = 0.5;
    private static final int SAMPLES_PER_AXIS = 4;

    private PathCoverage() {
    }

    public static SequencedSet<Point> unbuildableCells(List<Vec2> polyline, int scale, int width, int height) {
        SequencedSet<Point> covered = new LinkedHashSet<>();
        if (polyline.size() < 2 || width <= 0 || height <= 0) {
            return covered;
        }

        double halfWidth = PATH_WIDTH_CELLS * scale / 2.0;
        double minX = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (Vec2 p : polyline) {
            minX = Math.min(minX, p.x());
            maxX = Math.max(maxX, p.x());
            minY = Math.min(minY, p.y());
            maxY = Math.max(maxY, p.y());
        }

        // Also what keeps this safe on a grid where only some cells exist.
        int minCellX = clamp((int) Math.floor((minX - halfWidth) / scale), 0, width - 1);
        int maxCellX = clamp((int) Math.floor((maxX + halfWidth) / scale), 0, width - 1);
        int minCellY = clamp((int) Math.floor((minY - halfWidth) / scale), 0, height - 1);
        int maxCellY = clamp((int) Math.floor((maxY + halfWidth) / scale), 0, height - 1);

        for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
            for (int cellY = minCellY; cellY <= maxCellY; cellY++) {
                double coverage = coverageFraction(polyline, cellX * (double) scale, cellY * (double) scale, scale, halfWidth);
                if (coverage >= COVERAGE_THRESHOLD) {
                    covered.add(new Point(cellX, cellY));
                }
            }
        }
        return covered;
    }

    private static double coverageFraction(List<Vec2> polyline, double cellLeft, double cellTop, int scale, double halfWidth) {
        int inside = 0;
        for (int sx = 0; sx < SAMPLES_PER_AXIS; sx++) {
            for (int sy = 0; sy < SAMPLES_PER_AXIS; sy++) {
                double x = cellLeft + (sx + 0.5) * scale / SAMPLES_PER_AXIS;
                double y = cellTop + (sy + 0.5) * scale / SAMPLES_PER_AXIS;
                if (distanceToPolyline(polyline, x, y) <= halfWidth) {
                    inside++;
                }
            }
        }
        return (double) inside / (SAMPLES_PER_AXIS * SAMPLES_PER_AXIS);
    }

    private static double distanceToPolyline(List<Vec2> polyline, double x, double y) {
        double minDistance = Double.MAX_VALUE;
        for (int i = 0; i < polyline.size() - 1; i++) {
            minDistance = Math.min(minDistance, distanceToSegment(polyline.get(i), polyline.get(i + 1), x, y));
        }
        return minDistance;
    }

    private static double distanceToSegment(Vec2 a, Vec2 b, double x, double y) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double lengthSquared = dx * dx + dy * dy;
        double t = lengthSquared == 0.0 ? 0.0 : ((x - a.x()) * dx + (y - a.y()) * dy) / lengthSquared;
        t = Math.clamp(t, 0.0, 1.0);
        double px = a.x() + t * dx;
        double py = a.y() + t * dy;
        return Math.hypot(x - px, y - py);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
