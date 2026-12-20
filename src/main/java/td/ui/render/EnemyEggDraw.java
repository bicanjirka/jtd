package td.ui.render;

/**
 * The outline around a shielded enemy, whatever its shape. Its colour says which damage it stops; it
 * doesn't follow how much shield is left: the bar says that.
 *
 * @param radiusX half its width, in pixels
 * @param radiusY half its height, in pixels
 * @param closed  how far up the body the shell has closed as the shield lands: {@code 0} at the feet, {@code 1} whole
 * @param flash   {@code 1} when a hit just landed on a shield, falling to {@code 0}
 * @param seed    this enemy's, so eggs don't breathe in step
 * @param seconds the wall clock
 * @param alpha   {@code 1} in full view, fading with a cloaked body
 */
public record EnemyEggDraw(ShieldLook look, float x, float y, float radiusX, float radiusY, float closed, float flash, float seed, float seconds,
                           float alpha) implements EnemyOverlayDraw {
}
