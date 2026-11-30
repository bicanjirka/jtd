package td.ui.render;

/**
 * A dead enemy's fade, its {@code body} where it died.
 *
 * @param fadeProgress {@code 0} when it died, {@code 1} fully faded
 */
public record EnemyFadeDraw(EnemyBodyDraw body, float fadeProgress) implements EnemyDraw {
}
