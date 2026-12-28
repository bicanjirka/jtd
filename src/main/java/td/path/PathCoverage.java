package td.path;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedSet;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;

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

    private record Segment(Vec2 a, Vec2 b) {

        /** Whether along {@code axis} it comes within {@code reach} of the stretch {@code from} to {@code to}: one that does not is no nearer. */
        boolean comesWithin(double reach, double from, double to, ToDoubleFunction<Vec2> axis) {
            double one = axis.applyAsDouble(this.a);
            double other = axis.applyAsDouble(this.b);
            return Math.max(one, other) >= from - reach && Math.min(one, other) <= to + reach;
        }

        double distanceTo(double x, double y) {
            double dx = this.b.x() - this.a.x();
            double dy = this.b.y() - this.a.y();
            double lengthSquared = dx * dx + dy * dy;
            double t = lengthSquared == 0.0 ? 0.0 : ((x - this.a.x()) * dx + (y - this.a.y()) * dy) / lengthSquared;
            t = Math.clamp(t, 0.0, 1.0);
            return Math.hypot(x - (this.a.x() + t * dx), y - (this.a.y() + t * dy));
        }
    }

    public static SequencedSet<Point> unbuildableCells(List<Vec2> polyline, int scale, int width, int height) {
        SequencedSet<Point> covered = new LinkedHashSet<>();
        if (polyline.size() < 2 || width <= 0 || height <= 0) {
            return covered;
        }

        double halfWidth = PATH_WIDTH_CELLS * scale / 2.0;
        List<Segment> segments = IntStream.range(1, polyline.size()).mapToObj(i -> new Segment(polyline.get(i - 1), polyline.get(i))).toList();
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
            double left = cellX * (double) scale;
            List<Segment> beside = segments.stream().filter(segment -> segment.comesWithin(halfWidth, left, left + scale, Vec2::x)).toList();
            for (int cellY = minCellY; cellY <= maxCellY; cellY++) {
                double top = cellY * (double) scale;
                List<Segment> near = beside.stream().filter(segment -> segment.comesWithin(halfWidth, top, top + scale, Vec2::y)).toList();
                if (coverageFraction(near, left, top, scale, halfWidth) >= COVERAGE_THRESHOLD) {
                    covered.add(new Point(cellX, cellY));
                }
            }
        }
        return covered;
    }

    private static double coverageFraction(List<Segment> near, double cellLeft, double cellTop, int scale, double halfWidth) {
        int inside = 0;
        for (int sx = 0; sx < SAMPLES_PER_AXIS; sx++) {
            for (int sy = 0; sy < SAMPLES_PER_AXIS; sy++) {
                double x = cellLeft + (sx + 0.5) * scale / SAMPLES_PER_AXIS;
                double y = cellTop + (sy + 0.5) * scale / SAMPLES_PER_AXIS;
                if (near.stream().anyMatch(segment -> segment.distanceTo(x, y) <= halfWidth)) {
                    inside++;
                }
            }
        }
        return (double) inside / (SAMPLES_PER_AXIS * SAMPLES_PER_AXIS);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
