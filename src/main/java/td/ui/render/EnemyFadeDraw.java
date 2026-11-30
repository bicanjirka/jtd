package td.ui.render;

/**
 * A dead enemy's fade, its {@code body} where it died.
 *
 * @param growth       how far a body of one outline has expanded past its scale, in pixels
 * @param fadeProgress {@code 0} when it died, {@code 1} fully faded
 */
public record EnemyFadeDraw(EnemyBodyDraw body, float growth, float fadeProgress) implements EnemyDraw {
}
