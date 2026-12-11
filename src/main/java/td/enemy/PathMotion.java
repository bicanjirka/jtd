package td.enemy;

import td.board.BoardGeometry;
import td.path.ArcLengthPath;
import td.path.Breach;
import td.path.Lane;
import td.path.PathPose;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.LoadedLevel;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;

/**
 * A mob's position along its course, which may be longer than its lane and in pieces: arc-length distance, so curves
 * and diagonals move at the same pace as straight legs, plus a fixed formation offset.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class PathMotion {

    /**
     * Scale of {@link #progression()}: fine enough that mobs a fraction of a percent apart still
     * compare distinctly.
     */
    private static final int PROGRESSION_SCALE = 1_000_000;
    private static final double THROW_STEP = 1;

    private final Supplier<BoardGeometry> board;
    /**
     * Formation offset in world space, fixed at spawn from the path's facing there. Not re-rotated
     * with the path's tangent each tick: that would warp a member's speed on curves and make it
     * jump at sharp corners.
     */
    private final double offsetX;
    private final double offsetY;
    private final WalkTrail trail = new WalkTrail();

    private Lane lane;
    private Course course;
    /** What its progress is a share of: the length of its lane as that runs now, or of a course in pieces. */
    private double measure;
    private double distanceIntoLap = 0;
    /** Where the last advance took it from; where it is, if it has been moved since. */
    private double advancedFrom = 0;
    /** Where on the path this mob appeared: a summon or a hatchling appears where its parent was. */
    private double startDistance = 0;
    private double x;
    private double y;
    private double prevX;
    private double prevY;
    private double facingRadians = 0;
    /** How far it has moved along its path in all, and as of the previous advance: what its stride follows. */
    private double walked = 0;
    private double prevWalked = 0;
    /** Whether the last advance took it over the joint between two pieces of its course. */
    private boolean crossed;
    /** Whether it took it over the middle of one. */
    private boolean cameHalfWay;

    /** @param localOffset relative to the spawn-point facing: {@code x} forward, {@code y} lateral */
    PathMotion(Way way, LoadedLevel level, int pathIndex, Vec2 localOffset, Supplier<BoardGeometry> board) {
        this.board = board;
        this.lane = level.laneAt(pathIndex);
        this.course = Course.of(way.courseOn(level, pathIndex), this.lane.path().points());
        this.measure = this.course().map(ArcLengthPath::totalLength).orElse(0.0);
        double spawnFacing = switch (this.course) {
            case Course.Along(ArcLengthPath arcPath) -> arcPath.poseAt(0).facingRadians();
            case Course.Standing _ -> 0.0;
        };
        double cos = Math.cos(spawnFacing);
        double sin = Math.sin(spawnFacing);
        this.offsetX = localOffset.x() * cos - localOffset.y() * sin;
        this.offsetY = localOffset.x() * sin + localOffset.y() * cos;
        this.jumpTo(0);
    }

    BoardGeometry board() {
        return this.board.get();
    }

    double x() {
        return this.x;
    }

    double y() {
        return this.y;
    }

    /** Position as of the previous advance, the interpolation source. */
    double prevX() {
        return this.prevX;
    }

    double prevY() {
        return this.prevY;
    }

    /**
     * The path's exact facing at this position, never derived from a tick's pixel delta: at a sub-pixel speed that
     * delta rounds to nothing and its angle collapses to zero.
     */
    double facingRadians() {
        return this.facingRadians;
    }

    /** How far it has moved in all, {@code interpolationAlpha} of the way from the previous advance to now. */
    double walked(double interpolationAlpha) {
        return this.prevWalked + (this.walked - this.prevWalked) * interpolationAlpha;
    }

    /** How far it had moved in all as of {@code ticks} advances before the last. */
    double walkedBefore(int ticks) {
        return this.trail.before(ticks);
    }

    /** What it walks; empty for a mob that holds where it stands. */
    Optional<ArcLengthPath> course() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> Optional.of(path);
            case Course.Standing _ -> Optional.empty();
        };
    }

    /** The piece of its course it is on, the first being 0. */
    int piece() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> path.pieceAt(this.distanceIntoLap);
            case Course.Standing _ -> 0;
        };
    }

    /** How far into that piece it is. */
    double walkedInPiece() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> this.distanceIntoLap - path.pieceStart(path.pieceAt(this.distanceIntoLap));
            case Course.Standing _ -> 0.0;
        };
    }

    /** Whether it is more than half way along the piece of its course it is on. */
    boolean isPastHalfOfPiece() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> this.distanceIntoLap > middleOf(path, path.pieceAt(this.distanceIntoLap));
            case Course.Standing _ -> false;
        };
    }

    private static double middleOf(ArcLengthPath path, int piece) {
        return (path.pieceStart(piece) + path.pieceEnd(piece)) / 2;
    }

    /** Whether the last advance took it over the middle of a piece of its course. */
    boolean hasComeHalfWay() {
        return this.cameHalfWay;
    }

    /** Whether the last advance took it over the joint between two pieces of its course. */
    boolean hasCrossed() {
        return this.crossed;
    }

    /**
     * How near it is to leaking, by the length of its lane, so mobs on lanes of different lengths rank by how close they
     * are, and so do those of one lane whichever way along it they took.
     */
    int progression() {
        return (int) Math.round(this.progress() * PROGRESSION_SCALE);
    }

    /** {@link #progression} as a share, from 0 to 1; none for a mob that holds where it stands. */
    float share() {
        return (float) Math.clamp(this.progress(), 0.0, 1.0);
    }

    private double progress() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) ->
                    (this.distanceIntoLap + (this.measure - path.totalLength())) / this.measure;
            case Course.Standing _ -> 0.0;
        };
    }

    /** How far it still has to walk to its path's end; none for a mob that holds where it stands. */
    double distanceToEnd() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> Math.max(0.0, path.totalLength() - this.distanceIntoLap);
            case Course.Standing _ -> 0.0;
        };
    }

    /**
     * Whether the path walked from {@link #startDistance} to here came within {@code radius} of the
     * point. The formation offset shifts the whole walk; the board clamp at the edges is ignored.
     */
    boolean walkedWithin(double pointX, double pointY, double radius) {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> path.passesWithin(pointX - this.offsetX, pointY - this.offsetY,
                    radius, this.startDistance, this.distanceIntoLap);
            case Course.Standing _ -> Math.hypot(this.x - pointX, this.y - pointY) <= radius;
        };
    }

    /** Where this mob stands after walking {@code distance} further, or back, held on the piece of its course it is on. */
    Vec2 positionAfter(double distance) {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> {
                PathPose pose = path.poseAt(path.heldOnPiece(path.pieceAt(this.distanceIntoLap),
                        this.distanceIntoLap + distance));
                BoardGeometry geometry = this.board.get();
                yield new Vec2(clampOntoBoard(pose.position().x(), this.offsetX, geometry.maxX()),
                        clampOntoBoard(pose.position().y(), this.offsetY, geometry.maxY()));
            }
            case Course.Standing _ -> new Vec2(this.x, this.y);
        };
    }

    boolean isOnBoard() {
        BoardGeometry geometry = this.board.get();
        return this.x >= 0 && this.x <= geometry.maxX() && this.y >= 0 && this.y <= geometry.maxY();
    }

    /** Its lane as it walks it. */
    Lane lane() {
        return this.lane;
    }

    /** Whether its course is its lane, once. */
    private boolean walksItsLane() {
        return this.course().filter(path -> path.pieces() == 1).isPresent();
    }

    /** The wall of {@code breach} came down, and its lane runs as {@code now}: it goes through if it has yet to come there. */
    void wallFell(Breach breach, Lane now) {
        if (!this.walksItsLane()) {
            return;
        }
        this.measure = now.course().map(ArcLengthPath::totalLength).orElse(0.0);
        OptionalDouble wall = this.lane.distanceTo(this.lane.shortcuts().get(breach.wall()));
        if (wall.isPresent() && this.advancedFrom <= wall.getAsDouble()) {
            this.lane = this.lane.opened(breach);
            this.course = Course.of(this.lane.course(), this.lane.path().points());
            this.updatePosition();
        }
    }

    /** Places this freshly built mob where {@code other}, of the same lane, is, on the way along it that one is on. */
    void startWhere(PathMotion other) {
        if (this.walksItsLane() && other.walksItsLane()) {
            this.lane = other.lane;
            this.course = other.course;
        }
        this.jumpTo(other.distanceIntoLap);
    }

    /** Places this mob anywhere along the path with no interpolation from where it was. */
    void jumpTo(double distanceIntoLap) {
        this.distanceIntoLap = distanceIntoLap;
        this.advancedFrom = distanceIntoLap;
        this.startDistance = distanceIntoLap;
        this.updatePosition();
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevWalked = this.walked;
    }

    /**
     * Moves {@code distance} along the path at once, back along it if negative, held just short of the end of the piece of its course it is
     * on, so a shove never makes a leak; the stretch it skips counts as walked.
     */
    void shove(double distance) {
        switch (this.course) {
            case Course.Along(ArcLengthPath path) -> {
                int piece = path.pieceAt(this.distanceIntoLap);
                double end = path.pieceEnd(piece);
                double before = this.distanceIntoLap;
                this.distanceIntoLap = Math.clamp(this.distanceIntoLap + distance, Math.min(path.pieceStart(piece), before),
                        Math.max(before, end - 1));
                this.advancedFrom = this.distanceIntoLap;
                this.walked += this.distanceIntoLap - before;
                this.updatePosition();
            }
            case Course.Standing _ -> {
            }
        }
    }

    /**
     * Shoves it {@code distance}, but no further than the path stays on the board, with no interpolation from where it was.
     *
     * @return how far it came
     */
    double throwBy(double distance) {
        double from = this.distanceIntoLap;
        this.shove(distance);
        double back = -Math.copySign(THROW_STEP, distance);
        while (distance != 0 && !this.isOnBoard() && (this.distanceIntoLap + back - from) * distance >= 0) {
            this.shove(back);
        }
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevWalked = this.walked;
        return this.distanceIntoLap - from;
    }

    /**
     * Moves {@code distance} along the path, but no further than to where the next piece of its course begins, with no
     * interpolation from the last.
     *
     * @return true if that reaches the path's end; the position then stays where it was
     */
    boolean advance(double distance) {
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevWalked = this.walked;
        boolean reachedEnd = switch (this.course) {
            case Course.Along(ArcLengthPath path) -> {
                int piece = path.pieceAt(this.distanceIntoLap);
                double before = this.distanceIntoLap;
                this.advancedFrom = before;
                this.distanceIntoLap += distance;
                this.crossed = piece < path.pieces() - 1 && this.distanceIntoLap >= path.pieceEnd(piece);
                double middle = middleOf(path, piece);
                this.cameHalfWay = before <= middle && this.distanceIntoLap > middle;
                if (this.crossed) {
                    this.distanceIntoLap = path.pieceEnd(piece);
                }
                this.walked += this.crossed ? this.distanceIntoLap - before : distance;
                yield this.distanceIntoLap >= path.totalLength();
            }
            case Course.Standing _ -> false;
        };
        this.trail.add(this.walked);
        if (reachedEnd) {
            return true;
        }
        this.updatePosition();
        if (this.crossed) {
            this.prevX = this.x;
            this.prevY = this.y;
        }
        return false;
    }

    /**
     * The offset is clamped to the board only while the path point is on the board: clamping keeps
     * a formation member targetable, and skipping it off-board lets enemies walk in from and out to
     * off-screen.
     */
    private void updatePosition() {
        switch (this.course) {
            case Course.Along(ArcLengthPath path) -> {
                PathPose pose = path.poseAt(this.distanceIntoLap);
                BoardGeometry geometry = this.board.get();
                this.x = clampOntoBoard(pose.position().x(), this.offsetX, geometry.maxX());
                this.y = clampOntoBoard(pose.position().y(), this.offsetY, geometry.maxY());
                this.facingRadians = pose.facingRadians();
            }
            case Course.Standing(Vec2 at) -> {
                this.x = at.x() + this.offsetX;
                this.y = at.y() + this.offsetY;
            }
        }
    }

    private static double clampOntoBoard(double pathPosition, double offset, int max) {
        if (pathPosition < 0 || pathPosition > max) {
            return pathPosition + offset;
        }
        return Math.max(0, Math.min(pathPosition + offset, max));
    }

    /** What the mob walks: a path, or, on a lane of no length, the spot where it holds. */
    private sealed interface Course {

        static Course of(Optional<ArcLengthPath> course, List<Vec2> points) {
            Vec2 first = points.isEmpty() ? new Vec2(0, 0) : points.getFirst();
            return course.map(Course::along).orElseGet(() -> new Standing(first));
        }

        private static Course along(ArcLengthPath path) {
            return new Along(path);
        }

        record Along(ArcLengthPath path) implements Course {
        }

        record Standing(Vec2 at) implements Course {
        }
    }
}
