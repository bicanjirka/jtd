package td.tower.burst;

import td.path.Vec2;

/**
 * A stone that burst.
 *
 * @param core    the radius it dealt full damage within, in pixels
 * @param edge    the radius its weaker edge reached, in pixels
 * @param tick when it landed
 * @param charged whether it carried an Arc, which starts from there
 */
public record Blast(Vec2 at, float core, float edge, int tick, boolean charged) {

    /** A stone that landed {@code at} at {@code tick} and carried nothing. */
    static Blast plain(Vec2 at, float core, float edge, int tick) {
        return new Blast(at, core, edge, tick, false);
    }

    Blast withCharged(boolean carried) {
        return new Blast(this.at, this.core, this.edge, this.tick, carried);
    }
}
