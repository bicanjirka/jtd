package td.tower.burst;

import td.enemy.EnemyMob;
import td.path.Vec2;

import java.util.Optional;

/**
 * A Storm Cloud overhead now.
 *
 * @param at       where it hangs, over the ground
 * @param over     the enemy it follows; empty once it stays where that enemy fell
 * @param radius   how far from its middle its bolts reach, in pixels
 * @param formedAt the tick it formed
 * @param endsAt   the tick it is gone
 */
public record StormCloud(Vec2 at, Optional<EnemyMob> over, float radius, int formedAt, int endsAt) {

    /** A cloud hanging at {@code at} that follows no enemy. */
    static StormCloud staying(Vec2 at, float radius, int formedAt, int endsAt) {
        return new StormCloud(at, Optional.empty(), radius, formedAt, endsAt);
    }

    /** This cloud following {@code enemy}, if there is one. */
    StormCloud withOver(Optional<EnemyMob> enemy) {
        return new StormCloud(this.at, enemy, this.radius, this.formedAt, this.endsAt);
    }
}
