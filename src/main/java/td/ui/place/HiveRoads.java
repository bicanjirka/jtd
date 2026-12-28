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

    private final List<Road> roads = new ArrayList<>();

    /** A stretch of ground some lane runs on, from its first point to its last. */
    record Road(List<Vec2> line, boolean open) {

        Road {
            line = List.copyOf(line);
        }

        /** Whether it runs over a cell of {@code landmark}. */
        boolean runsOver(Landmark landmark) {
            return this.line.stream().anyMatch(at -> landmark.takes((int) Math.floor(at.x()), (int) Math.floor(at.y())));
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
            this.lay(walked(stage.lanes().get(i), scale), open);
        }
    }

    /** Lays what of {@code lane} runs on ground no lane before it took; the first lane's ground is every act's main road. */
    private void lay(List<Vec2> lane, boolean open) {
        List<Road> before = List.copyOf(this.roads);
        List<Vec2> own = new ArrayList<>();
        for (int i = 0; i <= lane.size(); i++) {
            boolean ends = i == lane.size() || isTaken(before, lane.get(i));
            if (!ends) {
                if (own.isEmpty() && i > 0) {
                    own.add(lane.get(i - 1));
                }
                own.add(lane.get(i));
                continue;
            }
            if (own.size() * STEP >= SHORTEST) {
                if (i < lane.size()) {
                    own.add(lane.get(i));
                }
                this.roads.add(new Road(own, open || before.isEmpty()));
            }
            own.clear();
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

    /** All of them. */
    List<Road> all() {
        return List.copyOf(this.roads);
    }

    /** Whether {@code landmark} takes cells of a road that is closed: what bars a road is there for as long as that. */
    boolean isClosedAt(Landmark landmark) {
        return this.that(false).stream().anyMatch(road -> road.runsOver(landmark));
    }
}
