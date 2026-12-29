package td;

import td.path.Vec2;
import td.spell.AimInput;

/**
 * The pointer on the board and the way the hand is moving it: a point is towed behind it on a slack line, and the way
 * is from that point to the pointer whenever the line is taut. So the way turns along a smooth curve however the hand
 * shakes, a move shorter than the line leaves it alone, and it depends on the path alone, never on how fast or
 * in how many events the pointer went.
 *
 * @param at  where the pointer is, in board pixels
 * @param way from the towed point to the pointer when the line was last taut; no length until it first is
 */
record PointerTrail(Vec2 at, Vec2 towed, Vec2 way) {

    /** The line's length in board pixels, about a cell: longer is smoother, shorter turns sooner. */
    static final double LENGTH = 32;

    /** A pointer that came onto the board at {@code at}, and has no way yet. */
    static PointerTrail from(Vec2 at) {
        return new PointerTrail(at, at, new Vec2(0, 0));
    }

    /** The trail once the pointer moved to {@code to}. */
    PointerTrail moved(Vec2 to) {
        double x = to.x() - this.towed.x();
        double y = to.y() - this.towed.y();
        double pulled = Math.hypot(x, y);
        if (pulled < LENGTH) {
            return new PointerTrail(to, this.towed, this.way);
        }
        Vec2 taut = new Vec2(x * LENGTH / pulled, y * LENGTH / pulled);
        return new PointerTrail(to, new Vec2(to.x() - taut.x(), to.y() - taut.y()), taut);
    }

    /** The line through the pointer the way it is moving, or to {@code end} once that lies further off than a shake. */
    AimInput.Drawn lineTo(Vec2 end) {
        boolean drawn = Math.hypot(end.x() - this.at.x(), end.y() - this.at.y()) >= LENGTH;
        return new AimInput.Drawn(this.at,
                drawn ? end : new Vec2(this.at.x() + this.way.x(), this.at.y() + this.way.y()));
    }
}
