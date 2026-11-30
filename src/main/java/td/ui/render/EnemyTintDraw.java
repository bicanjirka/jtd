package td.ui.render;

/**
 * A colour laid over a live enemy's own {@code body}, matching it as it turns, walks and swells.
 *
 * @param strength how strongly it shows, from {@code 0} to {@code 1}
 * @param alpha    {@code 1} in full view, fading with a cloaked body
 */
public record EnemyTintDraw(EnemyBodyDraw body, EnemyTintLook tint, float strength, float alpha) implements EnemyOverlayDraw {
}
