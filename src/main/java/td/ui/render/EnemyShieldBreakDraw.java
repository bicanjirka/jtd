package td.ui.render;

/**
 * A shield's egg cracking apart round a live enemy, following game time since it reports an event.
 *
 * @param radiusX  half the egg's width, in pixels
 * @param radiusY  half its height, in pixels
 * @param progress {@code 0} when it broke, {@code 1} when gone
 * @param seed     this enemy's, so no two break alike
 * @param alpha    {@code 1} in full view, fading with a cloaked body
 */
public record EnemyShieldBreakDraw(ShieldLook look, float x, float y, float radiusX, float radiusY, float progress,
                                   float seed, float alpha) implements EnemyOverlayDraw {
}
