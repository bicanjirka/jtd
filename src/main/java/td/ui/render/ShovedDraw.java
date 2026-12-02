package td.ui.render;

/**
 * An enemy an ally's gust just carried along its path: streaks of wind behind it, fading over {@code progress} (0 to
 * 1).
 *
 * @param x       the centre of its art across
 * @param y       the centre of its art up and down
 * @param scale   its body scale, which sizes the streaks
 * @param heading the way it was carried, in radians
 */
public record ShovedDraw(float x, float y, float scale, double heading, float progress) implements EnemyPulseDraw {
}
