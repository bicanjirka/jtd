package td.enemy;

import td.board.BoardGeometry;
import td.path.ArcLengthPath;
import td.path.Breach;
import td.path.Lane;
import td.path.PathPose;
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

    /** Scale of {@link #progression()}: fine enough that mobs a fraction of a percent apart compare distinctly. */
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

    private Lane lane;
    private Course course;
    /**
     * What its progress is a share of: the length of its lane as that runs now, or of a course in pieces, and no less than
     * its lane's measure.
     */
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
    /** Where along its course it stood, written down as its health is. */
    private final TickSamples past = new TickSamples();
    private double turnedBackBy;
    /** The cut of its lane it flies now; empty while it walks. */
    private Optional<Flight> flight = Optional.empty();
    /** The way off its lane that water drags it, until it is back; empty while it keeps to its lane. */
    private Optional<Detour> detour = Optional.empty();
    private Carry carry = Carry.none();
    private boolean carriedOnce;

    /** @param localOffset relative to the spawn-point facing: {@code x} forward, {@code y} lateral */
    PathMotion(Way way, LoadedLevel level, int pathIndex, Vec2 localOffset, Supplier<BoardGeometry> board) {
        this.board = board;
        this.lane = level.laneAt(pathIndex);
        this.course = Course.of(way.courseOn(level, pathIndex), this.lane.path().points());
        this.measure = this.course().map(course -> this.lane.measureOf(course.totalLength())).orElse(0.0);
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

    /**
     * Where this mob stands after walking {@code distance} further, or back, held on the piece of its course it is on. One
     * off its lane walks back to it first.
     */
    Vec2 positionAfter(double distance) {
        if (this.detour.isPresent()) {
            Vec2 place = this.place();
            Detour now = this.detour.get();
            double back = now.back(place);
            return distance < back ? now.after(distance, place) : this.onLaneAfter(distance - back);
        }
        return this.onLaneAfter(distance);
    }

    private Vec2 onLaneAfter(double distance) {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> {
                PathPose pose = path.poseAt(path.heldOnPiece(path.pieceAt(this.distanceAlong),
                        this.distanceAlong + distance));
                yield this.standingAt(pose.position());
            }
            case Course.Standing _ -> this.place();
        };
    }

    boolean isOnBoard() {
        return this.board.get().containsPoint(this.x, this.y);
    }

    /** How far along its course it is. */
    double distance() {
        return this.distanceAlong;
    }

    /**
     * Whether a distance along its course and one along {@code other}'s, of the same lane, mean the same place: both run
     * the same way, at the same length. One flying a cut lands back on the course it left.
     */
    boolean sharesCourse(PathMotion other) {
        return this.lane.runsBackwards() == other.lane.runsBackwards()
                && (this.isFlying() || this.courseLength() == other.courseLength());
    }

    private double courseLength() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> path.totalLength();
            case Course.Standing _ -> 0.0;
        };
    }

    /** Its lane as it walks it. */
    Lane lane() {
        return this.lane;
    }

    /** Whether its course is its lane, once; not while it flies a cut of it. */
    boolean walksItsLane() {
        return this.flight.isEmpty() && this.course().filter(path -> path.pieces() == 1).isPresent();
    }

    /** From now on it is swept off its lane as {@code away} says; nothing while it is already. */
    void sweptTo(Detour away) {
        this.detour = this.detour.or(() -> Optional.of(away));
    }

    /** Whether water has it, or it has yet to walk back from where that left it. */
    boolean isOffLane() {
        return this.detour.isPresent();
    }

    /** Whether it flies a cut of its lane now. */
    boolean isFlying() {
        return this.flight.isPresent();
    }

    /**
     * How far a ground zone of {@code kind} reaches it, {@code own} by its traits: in flight or carried no more than one
     * Airborne.
     */
    GroundReach groundReach(ZoneKind kind, GroundReach own) {
        return this.flight.isEmpty() && !this.isCarriedNow() ? own : Flight.groundReach(kind, own);
    }

    /**
     * It is taken up after {@code afterTicks} more advances and carried back {@code distance} along its course at
     * {@code perTick} however fast it walks, held on the piece of its course it is on, so it never moves forward and
     * never back past where that piece begins. Nothing while it is to be carried or carried already.
     */
    void carryBack(int afterTicks, double distance, double perTick) {
        if (!this.isCarried() && !this.isOffLane()) {
            this.carry = Carry.back(afterTicks, distance, perTick);
            this.carriedOnce |= this.carry.isOn();
        }
    }

    /** Its carrier still holds it: a carry not held since its last advance sets it down where it is. */
    void holdUp() {
        this.carry = this.carry.heldUp();
    }

    /** Whether it is to be carried back, or carried now. */
    boolean isCarried() {
        return this.carry.isOn();
    }

    /** Whether it was ever to be carried back. */
    boolean wasCarried() {
        return this.carriedOnce;
    }

    private boolean isCarriedNow() {
        return this.carry.hasIt();
    }

    /** One step carried back; the carry ends once it is all done, or the piece's start holds it. */
    private void carriedOn() {
        double before = this.distanceAlong;
        this.shove(-this.carry.nextStep());
        this.carry = this.carry.gone(before - this.distanceAlong);
    }

    /** Where it took off, in board pixels, while it flies; empty while it walks. */
    Optional<Vec2> tookOffAt() {
        return this.flight.map(Flight::near);
    }

    /**
     * It flies from where it stands straight to {@code to}, further along its lane, and walks on along it from there.
     * Only one that walks its lane once flies.
     *
     * @return whether it took off
     */
    boolean flyTo(double to) {
        if (!this.walksItsLane()) {
            return false;
        }
        this.flight = Flight.over(this.lane, this.distanceAlong, to);
        this.flight.ifPresent(flown -> {
            this.course = new Course.Along(flown.course());
            this.updatePosition();
        });
        return this.flight.isPresent();
    }

    /** It lands: back on its lane's course where the cut ends, and so is every place it was written down at. */
    private void land(Flight flown) {
        this.flight = Optional.empty();
        this.course = Course.of(this.lane.course(), this.lane.path().points());
        this.past.restate(flown::onLane);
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
        this.measure = now.measure();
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
        this.detour = other.detour;
        this.updatePosition();
        this.prevX = this.x;
        this.prevY = this.y;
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
        this.past.clear();
        // Short of the end of the first piece, so one standing on its entrance still crosses out by it.
        this.jumpTo(Math.clamp(back.totalLength() - walkedOfLane, 0, Math.nextDown(back.totalLength())));
        return true;
    }

    /** It enters, or enters again, by {@code lane} as that runs now, from its start with no past, if it walks it once. */
    void enterBy(Lane lane) {
        if (this.walksItsLane()) {
            this.past.clear();
            this.lane = lane;
            this.course = Course.of(lane.course(), lane.path().points());
            this.measure = lane.measure();
            this.jumpTo(0);
        }
    }

    /** Writes down where it stands now; called as its health is written down. */
    void record() {
        this.past.add(this.distanceAlong);
    }

    /**
     * Where along its course it stood about {@code ticks} live ticks ago: where it appeared if that was before it was
     * first written down.
     */
    private double distanceAgo(int ticks) {
        return this.past.reaches(ticks) ? this.past.ago(ticks) : this.startDistance;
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

    /** How far along its course the lowest spot of it straight below where it stands is, if there is one. */
    OptionalDouble lowestBelow() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> path.lowestBelow(this.x - this.offsetX, this.y - this.offsetY);
            case Course.Standing _ -> OptionalDouble.empty();
        };
    }

    /** Where it would stand {@code distance} along its course, and which way it would face there. */
    PathPose poseAt(double distance) {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> {
                PathPose pose = path.poseAt(distance);
                yield new PathPose(this.standingAt(pose.position()), pose.facingRadians());
            }
            case Course.Standing _ -> new PathPose(new Vec2(this.x, this.y), this.facingRadians);
        };
    }

    /**
     * It is set down {@code distance} along its course, short of its end. Its record of where it stood starts afresh, so
     * time turned back leaves it there.
     */
    void setDown(double distance) {
        this.past.clear();
        this.jumpTo(Math.clamp(distance, 0, Math.max(0, this.courseLength() - 1)));
    }

    /** Places this mob anywhere along the path with no interpolation from where it was. */
    void jumpTo(double distanceAlong) {
        this.detour = Optional.empty();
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
        this.detour = Optional.empty();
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
        this.carry = this.carry.goesOn();
        if (this.detour.isPresent()) {
            this.sweptOn(distance);
            return Step.WALKED;
        }
        if (this.isCarriedNow()) {
            this.carriedOn();
            return Step.WALKED;
        }
        this.carry = this.carry.waited();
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
        Optional<Flight> landed = this.flight.filter(flown -> flown.landsAt(this.distanceAlong));
        landed.ifPresent(this::land);
        return landed.isPresent() ? Step.LANDED : step;
    }

    /** One step of its way off its lane, or back to it. */
    private void sweptOn(double step) {
        Vec2 place = this.place();
        this.detour = this.detour.map(now -> now.next(step, place)).filter(now -> !now.isOver());
        this.updatePosition();
        this.detour.filter(now -> !now.isSwept()).ifPresent(_ -> {
            this.walked += Math.hypot(this.x - this.prevX, this.y - this.prevY);
            this.facingRadians = Math.atan2(place.y() - this.y, place.x() - this.x);
        });
    }

    private Step advance(ArcLengthPath path, double asked) {
        // A flight ends where its cut does, never past it.
        double distance = this.flight.map(flown -> flown.held(this.distanceAlong, asked)).orElse(asked);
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

    /** Its place on its lane, or where it holds: where it stands, but for one off its lane. */
    private Vec2 place() {
        return switch (this.course) {
            case Course.Along(ArcLengthPath path) -> this.standingAt(path.poseAt(this.distanceAlong).position());
            case Course.Standing(Vec2 at) -> new Vec2(at.x() + this.offsetX, at.y() + this.offsetY);
        };
    }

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
        this.detour.ifPresent(away -> {
            Vec2 at = away.at(new Vec2(this.x, this.y));
            this.x = at.x();
            this.y = at.y();
        });
    }

    /**
     * Where it stands at {@code onPath}, its formation offset added: held on the board only while that point is on it, so
     * a formation member stays targetable and enemies still walk in from and out to off-screen.
     */
    Vec2 standingAt(Vec2 onPath) {
        return new Vec2(clampOntoBoard(onPath.x(), this.offsetX, this.board.get().maxX()),
                clampOntoBoard(onPath.y(), this.offsetY, this.board.get().maxY()));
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
