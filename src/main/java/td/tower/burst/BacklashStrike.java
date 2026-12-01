package td.tower.burst;

import td.enemy.EnemyMob;

/**
 * Backlash striking {@code enemy} at {@code tick} with what would have helped it.
 *
 * @param share the strike against the enemy's maximum health
 */
public record BacklashStrike(EnemyMob enemy, float share, int tick) {
}
