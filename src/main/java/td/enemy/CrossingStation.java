package td.enemy;

import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Vec2;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A place where another lane crosses the one an enemy walks.
 *
 * @param distance     how far along the enemy's lane it is
 * @param lane         the lane that crosses there
 * @param laneDistance how far along that lane it is
 * @param at           where it is, in board pixels, facing the way the lane that crosses there runs
 */
public record CrossingStation(double distance, int lane, double laneDistance, PathPose at) {

    /** Every place another lane of {@code level} crosses lane {@code pathIndex}, the nearest its start first. */
    static List<CrossingStation> along(LoadedLevel level, int pathIndex) {
        return level.laneAt(pathIndex).course().map(own -> {
            List<CrossingStation> stations = new ArrayList<>();
            for (int other = 0; other < level.pathCount(); other++) {
                if (other != pathIndex) {
                    stations.addAll(crossedBy(own, level, other));
                }
            }
            stations.sort(Comparator.comparingDouble(CrossingStation::distance));
            return List.copyOf(stations);
        }).orElse(List.of());
    }

    private static CrossingStation at(double distance, Vec2 at, int other, ArcLengthPath crossing) {
        double along = crossing.nearest(at.x(), at.y()).along();
        return new CrossingStation(distance, other, along, new PathPose(at, crossing.poseAt(along).facingRadians()));
    }

    private static List<CrossingStation> crossedBy(ArcLengthPath own, LoadedLevel level, int other) {
        return level.laneAt(other).course()
                .map(crossing -> own.crossings(crossing).stream()
                        .map(distance -> at(distance, own.poseAt(distance).position(), other, crossing))
                        .toList())
                .orElse(List.of());
    }
}
