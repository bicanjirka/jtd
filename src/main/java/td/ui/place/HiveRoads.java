package td.ui.place;

import td.board.Landmark;
import td.path.ArcLengthPath;
import td.path.Path;
import td.path.Vec2;
import td.ui.render.PlaceStage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The roads of every act as the ground bears them: each stretch of ground once, however many lanes run on it, and whether
 * anybody comes by it in the round that comes. Measured in cells.
 */
final class HiveRoads {

    /** How near a road already laid a lane runs on its ground, in cells, and how finely lanes are walked. */
    private static final double SAME_GROUND = 0.3;
    static final double STEP = 0.2;
    /** A stretch shorter than this, in cells, is where two roads only meet. */
    private static final double SHORTEST = 0.8;
    /** How many steps a road's bed runs on over the ground of the road it meets: past the bend where the two part. */
    private static final int CARRIED_ON = 6;

    private final List<Road> roads = new ArrayList<>();

    /**
     * A stretch of ground the lane of number {@code lane} runs on before any other does, from its first point to its last, and its {@code bed}: the same carried on, the
     * way its lane goes, into the roads it meets, so that strips laid along both lie as one road.
     */
    record Road(int lane, List<Vec2> line, List<Vec2> bed, boolean open) {

        Road {
            line = List.copyOf(line);
            bed = List.copyOf(bed);
        }

        /** Whether it runs over a cell of {@code landmark}. */
        boolean runsOver(Landmark landmark) {
            return this.line.stream().anyMatch(at -> landmark.takes((int) Math.floor(at.x()), (int) Math.floor(at.y())));
        }

        /** In cells, how far {@code from} is from it. */
        double away(Vec2 from) {
            return nearest(this.line, from);
        }

        private static double nearest(List<Vec2> line, Vec2 to) {
            return line.stream().mapToDouble(at -> Math.hypot(at.x() - to.x(), at.y() - to.y())).min().orElse(Double.MAX_VALUE);
        }

        /** Whether {@code of} lies nearer than {@code reach} to it, in cells. */
        private boolean isWithin(double reach, Vec2 of) {
            for (Vec2 at : this.line) {
                if (Math.hypot(at.x() - of.x(), at.y() - of.y()) < reach) {
                    return true;
                }
            }
            return false;
        }
    }

    /** Those of {@code stage}, on a board of {@code scale} pixels a cell. */
    HiveRoads(PlaceStage stage, int scale) {
        for (int i = 0; i < stage.lanes().size(); i++) {
            boolean open = i >= stage.first() && i < stage.first() + stage.open();
            this.lay(i, walked(stage.lanes().get(i), scale), open);
        }
    }

    /** Lays what of {@code lane}, the one of that {@code number}, runs on ground no lane before it took; the first lane's ground is every act's main road. */
    private void lay(int number, List<Vec2> lane, boolean open) {
        List<Road> before = List.copyOf(this.roads);
        int from = 0;
        for (int i = 0; i <= lane.size(); i++) {
            if (i < lane.size() && !isTaken(before, lane.get(i))) {
                continue;
            }
            int first = Math.max(0, from - 1);
            int past = Math.min(lane.size(), i + 1);
            if ((i - first) * STEP >= SHORTEST) {
                List<Vec2> bed = lane.subList(Math.max(0, first - CARRIED_ON), Math.min(lane.size(), past + CARRIED_ON));
                this.roads.add(new Road(number, lane.subList(first, past), bed, open || before.isEmpty()));
            }
            from = i + 1;
        }
    }

    private static boolean isTaken(List<Road> before, Vec2 at) {
        return before.stream().anyMatch(road -> road.isWithin(SAME_GROUND, at));
    }

    private static List<Vec2> walked(Path lane, int scale) {
        Optional<ArcLengthPath> course = ArcLengthPath.of(lane);
        List<Vec2> points = new ArrayList<>();
        if (course.isPresent()) {
            double length = course.get().totalLength();
            for (double along = 0; along < length + STEP * scale; along += STEP * scale) {
                Vec2 at = course.get().poseAt(Math.min(along, length)).position();
                points.add(new Vec2(at.x() / scale, at.y() / scale));
            }
        }
        return points;
    }

    /** Those somebody comes by, or those nobody does. */
    List<Road> that(boolean open) {
        return this.roads.stream().filter(road -> road.open() == open).toList();
    }

    /** The one every act's first lane walks, the first way it was walked. */
    Road main() {
        return this.roads.getFirst();
    }

    /** The one that runs over a cell of {@code landmark}, if any does. */
    Optional<Road> over(Landmark landmark) {
        return this.roads.stream().filter(road -> road.runsOver(landmark)).findFirst();
    }

    /** Whether {@code road}, or another stretch of the same way beyond a road it crosses, runs over a cell of {@code landmark}. */
    boolean runsOver(Road road, Landmark landmark) {
        return this.roads.stream().anyMatch(stretch -> stretch.lane() == road.lane() && stretch.runsOver(landmark));
    }

    /** In cells, how far {@code from} is from the nearest road somebody comes by that is not {@code but}. */
    double toNextOpen(Road but, Vec2 from) {
        return this.that(true).stream().filter(road -> road != but).mapToDouble(road -> road.away(from)).min().orElse(Double.MAX_VALUE);
    }

    /** All of them. */
    List<Road> all() {
        return List.copyOf(this.roads);
    }

    /** Whether {@code landmark} takes cells of a road that is closed: what bars a road is there for as long as that. */
    boolean isClosedAt(Landmark landmark) {
        return this.that(false).stream().anyMatch(road -> road.runsOver(landmark));
    }
}
