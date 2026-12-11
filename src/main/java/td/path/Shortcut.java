package td.path;

/**
 * The way through a wall of a lane, as two distances along the lane as authored: where one who takes it leaves the lane,
 * and where they are back on it.
 *
 * @param wall which of its lane's walls it goes through, the first being 0
 * @param near where they leave it, in board pixels
 * @param far  where they are back on it
 */
public record Shortcut(int wall, double from, double to, Vec2 near, Vec2 far) {

    public Shortcut {
        if (from <= 0 || to <= from) {
            throw new IllegalArgumentException("No shortcut along a lane: from " + from + " to " + to);
        }
    }

    /** Through wall number {@code wall} of {@code lane}, between two distances along it. */
    static Shortcut along(ArcLengthPath lane, int wall, double from, double to) {
        if (to >= lane.totalLength()) {
            throw new IllegalArgumentException("No shortcut along a lane " + lane.totalLength() + " long: to " + to);
        }
        return new Shortcut(wall, from, to, lane.poseAt(from).position(), lane.poseAt(to).position());
    }

    /** Where its wall stands. */
    public Vec2 middle() {
        return new Vec2((this.near.x() + this.far.x()) / 2, (this.near.y() + this.far.y()) / 2);
    }

    /** How long the step through the wall is. */
    double step() {
        return Math.hypot(this.far.x() - this.near.x(), this.far.y() - this.near.y());
    }

    /** How much shorter it makes the lane. */
    double saves() {
        return this.to - this.from - this.step();
    }

    boolean overlaps(Shortcut other) {
        return this.from < other.to && other.from < this.to;
    }

    /** Whether it skips all of the lane that {@code other} skips. */
    boolean covers(Shortcut other) {
        return this.from <= other.from && other.to <= this.to;
    }
}
