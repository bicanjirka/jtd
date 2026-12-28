package td.ui.board;

import td.path.ArcLengthPath;
import td.path.Path;
import td.path.PathPose;
import td.path.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds where a lane runs on the ground of a lane before it, the same way: there one lane's marks are enough, and two
 * sets of them one over the other read as neither. Where two lanes only cross, each keeps its own.
 */
final class SharedGround {

    /** How near another lane's middle a lane runs on its ground, in cells. */
    private static final double NEAR_CELLS = 0.42;
    /** The cosine of the widest angle between two lanes that still run the same way. */
    private static final double SAME_WAY = Math.cos(Math.PI / 4);
    /** How finely a lane is walked, in cells: a stretch begins or ends half way between two steps. */
    private static final double STEP_CELLS = 0.25;

    private SharedGround() {
    }

    /**
     * For each of {@code lanes}, in their order, the stretches of it that run on the ground of one before it, on a board
     * of {@code scale} pixels a cell: none for the first, and none for a lane that shares no ground.
     */
    static List<List<ArcLengthPath.Span>> of(List<Path> lanes, int scale) {
        List<List<ArcLengthPath.Span>> shared = new ArrayList<>();
        List<Ground> before = new ArrayList<>();
        for (Path lane : lanes) {
            shared.add(before.isEmpty() ? List.of() : ArcLengthPath.of(lane).map(course -> sharedOf(course, before, scale)).orElse(List.of()));
            before.add(Ground.of(lane, NEAR_CELLS * scale));
        }
        return List.copyOf(shared);
    }

    private static List<ArcLengthPath.Span> sharedOf(ArcLengthPath course, List<Ground> before, int scale) {
        List<ArcLengthPath.Span> spans = new ArrayList<>();
        double step = STEP_CELLS * scale;
        double length = course.totalLength();
        boolean on = false;
        double from = 0;
        for (double along = 0; along < length + step; along += step) {
            double at = Math.min(along, length);
            boolean now = isShared(course.poseAt(at), before);
            if (now && !on) {
                from = Math.max(0, at - step / 2);
            }
            if (!now && on) {
                spans.add(new ArcLengthPath.Span(from, at - step / 2));
            }
            on = now;
        }
        if (on) {
            spans.add(new ArcLengthPath.Span(from, length));
        }
        return List.copyOf(spans);
    }

    private static boolean isShared(PathPose pose, List<Ground> before) {
        double wayX = Math.cos(pose.facingRadians());
        double wayY = Math.sin(pose.facingRadians());
        for (Ground ground : before) {
            if (ground.bears(pose.position().x(), pose.position().y(), wayX, wayY)) {
                return true;
            }
        }
        return false;
    }

    /**
     * One lane's ground, segment by segment: each with the box that holds all of the ground beside it, so most are told
     * apart from a spot by four comparisons.
     */
    private record Ground(double[] xs, double[] ys, double near) {

        static Ground of(Path lane, double near) {
            List<Vec2> points = lane.points();
            return new Ground(points.stream().mapToDouble(Vec2::x).toArray(), points.stream().mapToDouble(Vec2::y).toArray(), near);
        }

        /** Whether a lane that passes {@code x, y} running {@code wayX, wayY}, a heading of length 1, runs on it there. */
        boolean bears(double x, double y, double wayX, double wayY) {
            for (int i = 0; i + 1 < this.xs.length; i++) {
                double ax = this.xs[i];
                double ay = this.ys[i];
                double bx = this.xs[i + 1];
                double by = this.ys[i + 1];
                if (x < Math.min(ax, bx) - this.near || x > Math.max(ax, bx) + this.near
                        || y < Math.min(ay, by) - this.near || y > Math.max(ay, by) + this.near) {
                    continue;
                }
                double dx = bx - ax;
                double dy = by - ay;
                double length2 = dx * dx + dy * dy;
                if (length2 == 0 || dx * wayX + dy * wayY < SAME_WAY * Math.sqrt(length2)) {
                    continue;
                }
                double t = Math.clamp(((x - ax) * dx + (y - ay) * dy) / length2, 0.0, 1.0);
                if (Math.hypot(ax + t * dx - x, ay + t * dy - y) <= this.near) {
                    return true;
                }
            }
            return false;
        }
    }
}
