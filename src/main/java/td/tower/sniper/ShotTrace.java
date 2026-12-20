package td.tower.sniper;

import td.path.Vec2;

import java.util.Optional;

/**
 * A shot that has arrived, for drawing: what it was, how it struck and where.
 *
 * @param bullet   what it was
 * @param hop      the hop it was; empty for one the rifle fired
 * @param to       where its line ends, in pixels
 * @param strike   how it struck the enemy it flew at
 * @param landedAt the tick it arrived
 */
public record ShotTrace(Bullet bullet, Optional<Hop> hop, Vec2 to, Strike strike, int landedAt) {

    /** How a shot struck the enemy it flew at: not at all, or plainly, or as a crit. */
    public enum Strike {
        MISSED,
        HIT,
        CRIT
    }

    /** A shot straight from the rifle. */
    static ShotTrace of(Bullet bullet, Vec2 to, Strike strike, int landedAt) {
        return new ShotTrace(bullet, Optional.empty(), to, strike, landedAt);
    }

    /** This shot as the {@code hop} it was. */
    ShotTrace withHop(Hop hop) {
        return new ShotTrace(this.bullet, Optional.of(hop), this.to, this.strike, this.landedAt);
    }

    public boolean critical() {
        return this.strike == Strike.CRIT;
    }

    public boolean struck() {
        return this.strike != Strike.MISSED;
    }
}
