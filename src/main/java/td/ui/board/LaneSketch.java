package td.ui.board;

import td.path.ArcLengthPath;
import td.path.PathColor;
import td.path.Shortcut;
import td.ui.render.WallPlan;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;

/**
 * What the frame build draws of a level's lanes that nothing but the lanes change: each lane's course, the plan of its
 * walls and the walls that still stand. A change of lane publishes a new {@link LoadedLevel}, so one sketch serves
 * every frame of the level it was made of; it is a pure function of that level, not state kept between frames.
 */
final class LaneSketch {

    private final LoadedLevel level;
    private final List<Course> courses;
    private final WallPlan walls;
    private final List<Shortcut> standing;

    /** A lane's course as it runs now, and its colour. */
    record Course(ArcLengthPath line, PathColor color) {
    }

    private LaneSketch(LoadedLevel level, List<Course> courses, WallPlan walls, List<Shortcut> standing) {
        this.level = level;
        this.courses = courses;
        this.walls = walls;
        this.standing = standing;
    }

    /** The sketch of {@code level}. */
    static LaneSketch of(LoadedLevel level) {
        List<Course> courses = new ArrayList<>();
        List<Shortcut> standing = new ArrayList<>();
        for (PathRuntime lane : level.paths()) {
            ArcLengthPath.of(lane.path()).ifPresent(line -> courses.add(new Course(line, lane.color())));
            standing.addAll(lane.lane().standing());
        }
        return new LaneSketch(level, List.copyOf(courses), WallFrameBuilder.plan(level), List.copyOf(standing));
    }

    /** Whether it was made of {@code now}. */
    boolean isOf(LoadedLevel now) {
        return this.level == now;
    }

    LoadedLevel level() {
        return this.level;
    }

    /** Each lane's course as it runs now, of those long enough to have one. */
    List<Course> courses() {
        return this.courses;
    }

    /** What of its walls lies in the ground's kept picture; none for a level whose walls never come down. */
    WallPlan walls() {
        return this.walls;
    }

    /** The walls that stand, lane by lane. */
    List<Shortcut> standing() {
        return this.standing;
    }
}
