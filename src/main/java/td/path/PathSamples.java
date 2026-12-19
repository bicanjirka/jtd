package td.path;

import java.util.ArrayList;
import java.util.List;

/**
 * A board's paths as points an even step apart, so how much path lies within a circle is a count of them. Only what is
 * on the board is sampled: nothing can be hit on the way to its edge. Immutable.
 */
public final class PathSamples {

    private static final double STEP_PIXELS = 4.0;

    private final List<List<Vec2>> byPath;

    private PathSamples(List<List<Vec2>> byPath) {
        this.byPath = byPath.stream().map(List::copyOf).toList();
    }

    /** {@code paths} over a board of {@code width} by {@code height} pixels. */
    public static PathSamples of(List<Path> paths, int width, int height) {
        return new PathSamples(paths.stream().map(path -> sample(path, width, height)).toList());
    }

    private static List<Vec2> sample(Path path, int width, int height) {
        List<Vec2> points = new ArrayList<>();
        ArcLengthPath.of(path).ifPresent(lane -> {
            for (double d = 0; d <= lane.totalLength(); d += STEP_PIXELS) {
                Vec2 at = lane.poseAt(d).position();
                if (at.x() >= 0 && at.y() >= 0 && at.x() < width && at.y() < height) {
                    points.add(at);
                }
            }
        });
        return points;
    }

    public int pathCount() {
        return this.byPath.size();
    }

    /** Pixels of every path within {@code radius} pixels of {@code centre}. */
    public double within(Vec2 centre, double radius) {
        double total = 0;
        for (int path = 0; path < this.byPath.size(); path++) {
            total += this.within(centre, radius, path);
        }
        return total;
    }

    /** Pixels of the path numbered {@code path} within {@code radius} pixels of {@code centre}. */
    public double within(Vec2 centre, double radius, int path) {
        double r2 = radius * radius;
        return STEP_PIXELS * this.byPath.get(path).stream()
                .filter(p -> square(p.x() - centre.x()) + square(p.y() - centre.y()) <= r2).count();
    }

    private static double square(double v) {
        return v * v;
    }
}
