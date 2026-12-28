package td.ui.board;

import td.path.ArcLengthPath;
import td.path.FinishLine;
import td.path.Path;
import td.path.PathColor;
import td.path.Shortcut;
import td.path.Vec2;
import td.ui.enemy.RemainsFrameBuilder;
import td.ui.place.PlaceStages;
import td.ui.render.GroundSignDraw;
import td.ui.render.WallPlan;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What the frame build draws of a level's lanes that nothing but the lanes change: each lane's course, where it runs on
 * another's ground, and its end, the
 * plan of its walls, the walls that still stand, what its ground's sign lays after each count of rounds sent, the stages
 * its place goes through and what its bosses leave on it. A change of lane publishes a new {@link LoadedLevel}, so one sketch serves
 * every frame of the level it was made of; it is a pure function of that level, not state kept between frames.
 */
final class LaneSketch {

    private final LoadedLevel level;
    private final List<Course> courses;
    /** Those of the act before the one in play, as its last round left them; none in the first act. */
    private final List<Course> left;
    private final List<ArcLengthPath> lines;
    /** The corners of each lane's end, lane by lane; none for a lane too short to have a course. */
    private final List<List<Vec2>> ends;
    private final boolean turned;
    private final WallPlan walls;
    private final List<Shortcut> standing;
    private final List<List<GroundSignDraw>> signs;
    private final PlaceStages stages;
    private final List<RemainsFrameBuilder.LeftWhereItFell> remains;

    /**
     * A lane's course as it runs now, and its colour.
     *
     * @param lane   which of the lanes in play it is, the first being 0
     * @param marked the stretches of it that bear dashes and chevrons of its own: all but where it runs on the ground of a
     *               lane before it, whose marks are enough there
     */
    record Course(int lane, ArcLengthPath line, PathColor color, List<ArcLengthPath.Span> marked) {

        /** The course {@code line} of the lane of that number that runs on another lane's ground along {@code shared}, those stretches in their order. */
        static Course of(int lane, ArcLengthPath line, PathColor color, List<ArcLengthPath.Span> shared) {
            List<ArcLengthPath.Span> marked = new ArrayList<>();
            double from = 0;
            for (ArcLengthPath.Span other : shared) {
                if (other.from() > from) {
                    marked.add(new ArcLengthPath.Span(from, other.from()));
                }
                from = other.to();
            }
            if (from < line.totalLength()) {
                marked.add(new ArcLengthPath.Span(from, line.totalLength()));
            }
            return new Course(lane, line, color, List.copyOf(marked));
        }
    }

    private LaneSketch(LoadedLevel level, List<Course> courses, List<Course> left, List<ArcLengthPath> lines, List<List<Vec2>> ends, boolean turned,
            WallPlan walls, List<Shortcut> standing, List<List<GroundSignDraw>> signs, PlaceStages stages,
            List<RemainsFrameBuilder.LeftWhereItFell> remains) {
        this.level = level;
        this.courses = courses;
        this.left = left;
        this.lines = lines;
        this.ends = ends;
        this.turned = turned;
        this.walls = walls;
        this.standing = standing;
        this.signs = signs;
        this.stages = stages;
        this.remains = remains;
    }

    /** The sketch of {@code level}. */
    static LaneSketch of(LoadedLevel level) {
        List<Course> courses = coursesOf(level, level.paths());
        List<ArcLengthPath> lines = new ArrayList<>();
        List<List<Vec2>> ends = new ArrayList<>();
        List<Shortcut> standing = new ArrayList<>();
        boolean turned = false;
        for (PathRuntime lane : level.paths()) {
            turned |= lane.lane().runsBackwards();
            Optional<ArcLengthPath> line = ArcLengthPath.of(lane.path());
            if (line.isPresent()) {
                lines.add(line.get());
                double length = line.get().totalLength();
                ends.add(List.copyOf(new ArcLengthPath.Stretch(line.get(),
                        FinishLine.lanesEndFrom(length, lane.lane().measureOf(length), level.board().scale()), length).points()));
            } else {
                ends.add(List.of());
            }
            standing.addAll(lane.lane().standing());
        }
        List<List<GroundSignDraw>> signs = SignFrameBuilder.byRoundsSent(level);
        PlaceStages stages = PlaceStages.of(level, signs.getLast(), SignFrameBuilder.bossRound(level));
        return new LaneSketch(level, courses, coursesOf(level, lanesLeft(level)), List.copyOf(lines), List.copyOf(ends), turned,
                WallFrameBuilder.plan(level), List.copyOf(standing), signs, stages, RemainsFrameBuilder.of(level));
    }

    private static List<Course> coursesOf(LoadedLevel level, List<PathRuntime> lanes) {
        List<Path> running = new ArrayList<>();
        for (PathRuntime lane : lanes) {
            running.add(lane.path());
        }
        List<List<ArcLengthPath.Span>> shared = SharedGround.of(running, level.board().scale());
        List<Course> courses = new ArrayList<>();
        for (int at = 0; at < running.size(); at++) {
            Optional<ArcLengthPath> line = ArcLengthPath.of(running.get(at));
            if (line.isPresent()) {
                courses.add(Course.of(at, line.get(), lanes.get(at).color(), shared.get(at)));
            }
        }
        return List.copyOf(courses);
    }

    private static List<PathRuntime> lanesLeft(LoadedLevel level) {
        int act = level.acts().now();
        return act == 0 ? List.of() : level.lanesAt(level.acts().act().opensAfter().getFirst() - 1);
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

    /** Each lane's course of the act before the one in play, as it ran to that act's end; none in the first act. */
    List<Course> left() {
        return this.left;
    }

    /** The {@link #courses} without their colours. */
    List<ArcLengthPath> lines() {
        return this.lines;
    }

    /** Whether its lanes run turned over, from their ends to their starts. */
    boolean turned() {
        return this.turned;
    }

    /** What of its walls lies in the ground's kept picture; none for a level whose walls never come down. */
    WallPlan walls() {
        return this.walls;
    }

    /** The walls that stand, lane by lane. */
    List<Shortcut> standing() {
        return this.standing;
    }

    /** How many lanes it has, those too short to have a course among them. */
    int laneCount() {
        return this.ends.size();
    }

    /** The corners of lane {@code lane}'s end, its exit last; none for a lane too short to have a course. */
    List<Vec2> endOf(int lane) {
        return this.ends.get(lane);
    }

    /** What its ground's sign lays with {@code sent} rounds sent: the same list for the same count, so the kept picture holds. */
    List<GroundSignDraw> signs(int sent) {
        return this.signs.get(Math.clamp(sent, 0, this.signs.size() - 1));
    }

    /** The stages of the place it lies in. */
    PlaceStages stages() {
        return this.stages;
    }

    /** What its bosses leave on it. */
    List<RemainsFrameBuilder.LeftWhereItFell> remains() {
        return this.remains;
    }
}
