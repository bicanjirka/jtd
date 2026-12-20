package td.tower.scorcher;

import td.enemy.EnemyMob;

/**
 * An enemy the cone fed this tick.
 *
 * @param enemy         the enemy
 * @param fuelPerSecond what it was fed that comes to burn it, in points a second
 */
public record Caught(EnemyMob enemy, float fuelPerSecond) {
}
