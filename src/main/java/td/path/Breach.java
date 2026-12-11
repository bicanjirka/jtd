package td.path;

/**
 * A wall of a lane brought down, and what brought it down.
 *
 * @param wall which of its lane's walls, the first being 0
 * @param by   the id of the enemy that did
 * @param at   where that enemy was, in cells
 */
public record Breach(int wall, String by, Vec2 at, double facingRadians) {

    public Breach {
        if (wall < 0 || !Double.isFinite(at.x()) || !Double.isFinite(at.y()) || !Double.isFinite(facingRadians)) {
            throw new IllegalArgumentException("No wall brought down: " + wall + " at " + at + " facing " + facingRadians);
        }
    }
}
