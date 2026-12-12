package td.ui.board;

import td.path.ArcLengthPath;
import td.path.PathColor;
import td.path.Shortcut;
import td.ui.enemy.RemainsFrameBuilder;
import td.ui.render.GroundSignDraw;
import td.ui.render.WallPlan;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What the frame build draws of a level's lanes that nothing but the lanes change: each lane's course, the plan of its
 * walls, the walls that still stand, what its ground's sign lays after each count of rounds sent and what its bosses
 * leave where their lanes end. A change of lane publishes a new {@link LoadedLevel}, so one sketch serves
 * every frame of the level it was made of; it is a pure function of that level, not state kept between frames.
 */
final class LaneSketch {

    private final LoadedLevel level;
    private final List<Course> courses;
    private final WallPlan walls;
    private final List<Shortcut> standing;
    private final List<List<GroundSignDraw>> signs;
    private final List<RemainsFrameBuilder.LeftAtLaneEnd> atLaneEnds;

    /** A lane's course as it runs now, and its colour. */
    record Course(ArcLengthPath line, PathColor color) {
    }

    private LaneSketch(LoadedLevel level, List<Course> courses, WallPlan walls, List<Shortcut> standing,
            List<List<GroundSignDraw>> signs, List<RemainsFrameBuilder.LeftAtLaneEnd> atLaneEnds) {
        this.level = level;
        this.courses = courses;
        this.walls = walls;
        this.standing = standing;
        this.signs = signs;
        this.atLaneEnds = atLaneEnds;
    }

    /** The sketch of {@code level}. */
    static LaneSketch of(LoadedLevel level) {
        List<Course> courses = new ArrayList<>();
        List<Shortcut> standing = new ArrayList<>();
        for (PathRuntime lane : level.paths()) {
            Optional<ArcLengthPath> line = ArcLengthPath.of(lane.path());
            if (line.isPresent()) {
                courses.add(new Course(line.get(), lane.color()));
            }
            standing.addAll(lane.lane().standing());
        }
        return new LaneSketch(level, List.copyOf(courses), WallFrameBuilder.plan(level), List.copyOf(standing),
                SignFrameBuilder.byRoundsSent(level), RemainsFrameBuilder.atLaneEnds(level));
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

    /** What its ground's sign lays with {@code sent} rounds sent: the same list for the same count, so the kept picture holds. */
    List<GroundSignDraw> signs(int sent) {
        return this.signs.get(Math.clamp(sent, 0, this.signs.size() - 1));
    }

    /** What its bosses leave where their lanes end, each from the round after its own. */
    List<RemainsFrameBuilder.LeftAtLaneEnd> atLaneEnds() {
        return this.atLaneEnds;
    }
}
