package td.tower.sniper;

import td.path.Vec2;


/**
 * A shot that hopped on from one enemy to the next.
 *
 * @param from   where it hopped from, in pixels
 * @param bullet the hop itself, aimed at the next enemy, as the rounds the shot it hopped from was
 */
public record Hop(Vec2 from, Bullet bullet) {
}
