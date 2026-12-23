package td.tower.burst;

import td.enemy.EnemyMob;

/**
 * An enemy a Hexer has bound in an Effigy now.
 *
 * @param radius    how far round it the enemies whose losses it shares stand, in pixels
 * @param ticksLeft how long it has to run
 * @param castTicks how long it was cast for
 * @param boundAt   the tick it was bound
 */
public record EffigyHold(EnemyMob enemy, float radius, int ticksLeft, int castTicks, int boundAt) {

    /** {@code enemy} as it is bound at {@code tick}, with all of {@code castTicks} to run. */
    static EffigyHold boundAt(int tick, EnemyMob enemy, float radius, int castTicks) {
        return new EffigyHold(enemy, radius, castTicks, castTicks, tick);
    }

    /** This hold with {@code ticks} to run. */
    EffigyHold withTicksLeft(int ticks) {
        return new EffigyHold(this.enemy, this.radius, ticks, this.castTicks, this.boundAt);
    }
}
