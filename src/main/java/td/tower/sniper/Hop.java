package td.tower.sniper;

import td.enemy.EnemyMob;
import td.path.Vec2;

/**
 * A shot that hopped on from one enemy to the next.
 *
 * @param from   where it hopped from, in pixels
 * @param struck the enemy it hopped from
 * @param bullet the hop itself, aimed at the next enemy, as the rounds the shot it hopped from was
 */
public record Hop(Vec2 from, EnemyMob struck, Bullet bullet) {
}
