package td.tower.burst;

import td.enemy.EnemyMob;

/**
 * A Doom paying out on {@code enemy} at {@code tick}.
 *
 * @param strength   what it paid against the enemy's maximum health, at most {@code 1}
 * @param ranItsTime whether it ran its time out, so the bite could be seen coming; else something ended it early
 */
public record DoomBite(EnemyMob enemy, float strength, int tick, boolean ranItsTime) {
}
