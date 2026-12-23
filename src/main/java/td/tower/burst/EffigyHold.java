package td.tower.burst;

import td.enemy.EnemyMob;

/**
 * An enemy a Hexer has bound in an Effigy now.
 *
 * @param radius    how far round it the enemies whose losses it shares stand, in pixels
 * @param ticksLeft how long it has to run
 * @param castTicks how long it was cast for
 */
public record EffigyHold(EnemyMob enemy, float radius, int ticksLeft, int castTicks) {
}
