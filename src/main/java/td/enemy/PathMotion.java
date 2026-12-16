package td.enemy;

import td.board.BoardGeometry;
import td.path.ArcLengthPath;
import td.path.Breach;
import td.path.Lane;
import td.path.PathPose;
import td.path.Shortcut;
import td.path.Vec2;
import td.util.ThreadConfined;
import td.world.LoadedLevel;
import td.zone.ZoneKind;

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
    /** What one in flight floats over. */
    private static final GroundTrait IN_FLIGHT = GroundTrait.airborne();

    private final Supplier<BoardGeometry> board;
    /**
     * Formation offset in world space, fixed at spawn from the path's facing there. Not re-rotated
     * with the path's tangent each tick: that would warp a member's speed on curves and make it
     * jump at sharp corners.
     */
    private final double offsetX;
    private final double offsetY;

    private Lane lane;
    private Course course;
    /** What its progress is a share of: the length of its lane as that runs now, or of a course in pieces. */
    private double measure;
    private double distanceAlong = 0;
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
    /** Where along its course it stood, written down as its health is, as far back as the longest rewind reaches. */
    private final double[] past = new double[RewindAction.LONGEST_TICKS / MobHealth.SAMPLE_TICKS + 1];
    private int samples;
    private double turnedBackBy;
    /** The cut of its lane it flies now; empty while it walks. */
    private Optional<Flight> flight = Optional.empty();

    /**
     * A straight cut of its lane it flies, which its course takes in place of the lane between where it took off and
     * where it lands.
     *
     * @param from    where it took off, along its course and its lane alike
     * @param to      where it lands, along its lane
     * @param landing where it lands, along its course as it flies
     * @param near    where it took off, in board pixels
     */
    private record Flight(double from, double to, double landing, Vec2 near) {

        /** Where along its lane a place {@code along} its course as it flies is: on the cut, as far through it. */
        double onLane(double along) {
            if (along <= this.from) {
                return along;
            }
            if (along >= this.landing) {
                return along - this.landing + this.to;
            }
            return this.from + (along - this.from) / (this.landing - this.from) * (this.to - this.from);
        }
    }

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
            case Course.Along(ArcLengthPath path) -> path.pieceAt(this.distanceAlong);
            case Course.Standing _ -> 0;
        };
    }

    /** How far into that piece it is. */
    double walkedInPiece() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> this.distanceAlong - path.pieceStart(path.pieceAt(this.distanceAlong));
            case Course.Standing _ -> 0.0;
        };
    }

    /** Whether it is more than half way along the piece of its course it is on. */
    boolean isPastHalfOfPiece() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> this.distanceAlong > middleOf(path, path.pieceAt(this.distanceAlong));
            case Course.Standing _ -> false;
        };
    }

    private static double middleOf(ArcLengthPath path, int piece) {
        return (path.pieceStart(piece) + path.pieceEnd(piece)) / 2;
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
                    (this.distanceAlong + (this.measure - path.totalLength())) / this.measure;
            case Course.Standing _ -> 0.0;
        };
    }

    /** How far it still has to walk to its path's end; none for a mob that holds where it stands. */
    double distanceToEnd() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> Math.max(0.0, path.totalLength() - this.distanceAlong);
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
                    radius, this.startDistance, this.distanceAlong);
            case Course.Standing _ -> Math.hypot(this.x - pointX, this.y - pointY) <= radius;
        };
    }

    /** Where this mob stands after walking {@code distance} further, or back, held on the piece of its course it is on. */
    Vec2 positionAfter(double distance) {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> {
                PathPose pose = path.poseAt(path.heldOnPiece(path.pieceAt(this.distanceAlong),
                        this.distanceAlong + distance));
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

    /** How far along its course it is. */
    double distance() {
        return this.distanceAlong;
    }

    /** Its lane as it walks it. */
    Lane lane() {
        return this.lane;
    }

    /** Whether its course is its lane, once; not while it flies a cut of it. */
    private boolean walksItsLane() {
        return this.flight.isEmpty() && this.course().filter(path -> path.pieces() == 1).isPresent();
    }

    /** Whether it flies a cut of its lane now. */
    boolean isFlying() {
        return this.flight.isPresent();
    }

    /** How far a ground zone of {@code kind} reaches it, {@code own} by its traits: in flight no more than one Airborne. */
    GroundReach groundReach(ZoneKind kind, GroundReach own) {
        if (this.flight.isEmpty()) {
            return own;
        }
        GroundReach flying = IN_FLIGHT.groundReach(kind);
        return flying.compareTo(own) > 0 ? flying : own;
    }

    /** Where it took off, in board pixels, while it flies; empty while it walks. */
    Optional<Vec2> tookOffAt() {
        return this.flight.map(Flight::near);
    }

    /**
     * It flies from where it stands straight to {@code to}, further along its lane, by the same cut a fallen wall makes,
     * so how far it has to go stays defined all the way; it walks on along its lane from there. Only one that walks its
     * lane once flies; {@code by} is its id, as it would be of one that brought a wall down.
     *
     * @return whether it took off
     */
    boolean flyTo(double to, String by) {
        Optional<ArcLengthPath> path = this.course();
        if (!this.walksItsLane() || this.distanceAlong <= 0 || path.map(ArcLengthPath::totalLength).orElse(0.0) <= to
                || to <= this.distanceAlong) {
            return false;
        }
        Lane own = Lane.of(this.lane.path()).withShortcut(this.distanceAlong, to);
        Shortcut cut = own.shortcuts().getFirst();
        BoardGeometry geometry = this.board.get();
        Lane flown = own.opened(new Breach(cut.wall(), by, new Vec2(this.x / geometry.scale(), this.y / geometry.scale()),
                this.facingRadians));
        double step = Math.hypot(cut.far().x() - cut.near().x(), cut.far().y() - cut.near().y());
        this.flight = Optional.of(new Flight(this.distanceAlong, to, this.distanceAlong + step, cut.near()));
        this.course = Course.of(flown.course(), flown.path().points());
        this.updatePosition();
        return true;
    }

    /** It lands: back on its lane's course where the cut ends, and so is every place it was written down at. */
    private void land(Flight flown) {
        this.flight = Optional.empty();
        this.course = Course.of(this.lane.course(), this.lane.path().points());
        for (int i = 0; i < Math.min(this.samples, this.past.length); i++) {
            this.past[i] = flown.onLane(this.past[i]);
        }
        this.distanceAlong = flown.onLane(this.distanceAlong);
        this.advancedFrom = this.distanceAlong;
        this.updatePosition();
    }

    /**
     * The wall of {@code breach} came down, and its lane runs as {@code now}: it goes through if it has yet to come there.
     *
     * @return whether it does
     */
    boolean wallFell(Breach breach, Lane now) {
        if (!this.walksItsLane()) {
            return false;
        }
        this.measure = now.course().map(ArcLengthPath::totalLength).orElse(0.0);
        OptionalDouble wall = this.lane.distanceTo(this.lane.shortcuts().get(breach.wall()));
        if (wall.isPresent() && this.advancedFrom <= wall.getAsDouble()) {
            this.lane = this.lane.opened(breach);
            this.course = Course.of(this.lane.course(), this.lane.path().points());
            this.updatePosition();
            return true;
        }
        return false;
    }

    /** How far along its course it appeared. */
    double startDistance() {
        return this.startDistance;
    }

    /**
     * Places this freshly built mob where {@code other}, of the same lane and way, is, on the way along it that one is on:
     * on its course too, if this walks its lane once, so one born of a mob sent round by the entrance goes round with it.
     */
    void startWhere(PathMotion other) {
        if (this.walksItsLane() && other.course().isPresent()) {
            this.lane = other.lane;
            this.course = other.course;
        }
        this.jumpTo(other.distanceAlong);
    }

    /**
     * Its lane runs the other way from now on: it turns about where it stands and walks back the way it came. One that
     * stands no more than {@code grace} pixels from where its lane begins walks out by it and round the whole lane again,
     * so its course does not end there. Time turned back takes it back no further than where it turned, as its record of
     * where it stood starts afresh. Only one that walks its lane once, which runs forward, turns.
     *
     * @return whether it turned
     */
    boolean turnAbout(double grace) {
        if (!this.walksItsLane() || this.lane.runsBackwards()) {
            return false;
        }
        Lane turned = this.lane.turned();
        ArcLengthPath back = turned.course().orElseThrow();
        double walkedOfLane = this.distanceAlong;
        this.lane = turned;
        this.course = new Course.Along(walkedOfLane <= grace
                ? ArcLengthPath.stitched(List.of(ArcLengthPath.Stretch.whole(back), ArcLengthPath.Stretch.whole(back))) : back);
        this.samples = 0;
        // Short of the end of the first piece, so one standing on its entrance still crosses out by it.
        this.jumpTo(Math.clamp(back.totalLength() - walkedOfLane, 0, Math.nextDown(back.totalLength())));
        return true;
    }

    /** It has yet to enter, and will by {@code lane} as that runs now, from its start, if it walks its lane once. */
    void enterBy(Lane lane) {
        if (this.walksItsLane()) {
            this.lane = lane;
            this.course = Course.of(lane.course(), lane.path().points());
            this.measure = this.course().map(ArcLengthPath::totalLength).orElse(0.0);
            this.jumpTo(0);
        }
    }

    /** Writes down where it stands now; called as its health is written down. */
    void record() {
        this.past[this.samples % this.past.length] = this.distanceAlong;
        this.samples++;
    }

    /**
     * Where along its course it stood about {@code ticks} live ticks ago: where it appeared if that was before it was
     * first written down.
     */
    private double distanceAgo(int ticks) {
        int index = this.samples - 1 - Math.round((float) ticks / MobHealth.SAMPLE_TICKS);
        if (index < 0) {
            return this.startDistance;
        }
        return this.past[Math.max(index, this.samples - this.past.length) % this.past.length];
    }

    /**
     * Takes it back to where it stood {@code ticks} live ticks ago, held on the piece of its course it is on, with no
     * interpolation from where it was.
     */
    void turnBack(int ticks) {
        this.turnedBackBy = this.stepsBack(ticks);
        this.shove(this.distanceAgo(ticks) - this.distanceAlong);
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevWalked = this.walked;
    }

    /** How far {@link #turnBack} would take it back now, held on the piece of its course it is on. */
    double stepsBack(int ticks) {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> Math.max(0.0, this.distanceAlong
                    - Math.max(path.pieceStart(path.pieceAt(this.distanceAlong)), this.distanceAgo(ticks)));
            case Course.Standing _ -> 0.0;
        };
    }

    /** How far it was taken back the last time time was turned back for it. */
    double turnedBackBy() {
        return this.turnedBackBy;
    }

    /**
     * Places this freshly built mob where {@code fallen} stood {@code ticks} live ticks before it was last written down,
     * on its lane and course, held on the piece of it that it fell on.
     */
    void riseWhere(PathMotion fallen, int ticks) {
        this.lane = fallen.lane;
        this.course = fallen.course;
        this.measure = fallen.measure;
        this.jumpTo(switch (fallen.course) {
            case Course.Along(ArcLengthPath path) ->
                    path.heldOnPiece(path.pieceAt(fallen.distanceAlong), fallen.distanceAgo(ticks));
            case Course.Standing _ -> 0.0;
        });
    }

    /** Places this mob anywhere along the path with no interpolation from where it was. */
    void jumpTo(double distanceAlong) {
        this.distanceAlong = distanceAlong;
        this.advancedFrom = distanceAlong;
        this.startDistance = distanceAlong;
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
                int piece = path.pieceAt(this.distanceAlong);
                double end = path.pieceEnd(piece);
                double before = this.distanceAlong;
                this.distanceAlong = Math.clamp(this.distanceAlong + distance, Math.min(path.pieceStart(piece), before),
                        Math.max(before, end - 1));
                this.advancedFrom = this.distanceAlong;
                this.walked += this.distanceAlong - before;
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
        double from = this.distanceAlong;
        this.shove(distance);
        double back = -Math.copySign(THROW_STEP, distance);
        while (distance != 0 && !this.isOnBoard() && (this.distanceAlong + back - from) * distance >= 0) {
            this.shove(back);
        }
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevWalked = this.walked;
        return this.distanceAlong - from;
    }

    /** What one advance came to. */
    enum Step {
        WALKED,
        /** Over the middle of a piece of its course. */
        HALF_WAY,
        /** To the joint between two pieces of it. */
        CROSSED,
        /** To the path's end; the position then stays where it was. */
        ENDED,
        /** To the end of the cut it flew: it walks its lane again. */
        LANDED
    }

    /**
     * Moves {@code distance} along the path, but no further than to where the next piece of its course begins, with no
     * interpolation from the last.
     */
    Step advance(double distance) {
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevWalked = this.walked;
        Step step = switch (this.course) {
            case Course.Along(ArcLengthPath path) -> this.advance(path, distance);
            case Course.Standing _ -> Step.WALKED;
        };
        if (step == Step.ENDED) {
            return step;
        }
        this.updatePosition();
        if (step == Step.CROSSED) {
            this.prevX = this.x;
            this.prevY = this.y;
        }
        Optional<Flight> landed = this.flight.filter(flown -> this.distanceAlong >= flown.landing());
        landed.ifPresent(this::land);
        return landed.isPresent() ? Step.LANDED : step;
    }

    private Step advance(ArcLengthPath path, double asked) {
        // A flight ends where its cut does, never past it.
        double distance = this.flight.map(flown -> Math.max(0.0, Math.min(flown.landing() - this.distanceAlong, asked))).orElse(asked);
        int piece = path.pieceAt(this.distanceAlong);
        double before = this.distanceAlong;
        this.advancedFrom = before;
        this.distanceAlong += distance;
        if (piece < path.pieces() - 1 && this.distanceAlong >= path.pieceEnd(piece)) {
            this.distanceAlong = path.pieceEnd(piece);
            this.walked += this.distanceAlong - before;
            return Step.CROSSED;
        }
        this.walked += distance;
        if (this.distanceAlong >= path.totalLength()) {
            return Step.ENDED;
        }
        double middle = middleOf(path, piece);
        return before <= middle && this.distanceAlong > middle ? Step.HALF_WAY : Step.WALKED;
    }

    /**
     * The offset is clamped to the board only while the path point is on the board: clamping keeps
     * a formation member targetable, and skipping it off-board lets enemies walk in from and out to
     * off-screen.
     */
    private void updatePosition() {
        switch (this.course) {
            case Course.Along(ArcLengthPath path) -> {
                PathPose pose = path.poseAt(this.distanceAlong);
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
