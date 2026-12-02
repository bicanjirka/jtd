package td.ui.render;

/**
 * A dodged hit as a moment beside the body: the shot whips past and a puff of dust rises where it lands, plain and pale
 * so it never reads as a crit.
 *
 * @param x            just right of the enemy's body, in pixels
 * @param y            the enemy's centre, in pixels
 * @param cell         the board's cell, in pixels, which the moment is sized by
 * @param fadeProgress {@code 0} when it dodged, {@code 1} fully faded
 */
public record MissMarkDraw(float x, float y, float cell, float fadeProgress) implements EnemyOverlayDraw {
}
