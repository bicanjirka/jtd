package td.ui.render;

/**
 * A dodged hit as a moment beside the body: the shot slips round it and off, plain and pale so it never reads as a crit.
 *
 * @param x            the enemy's centre, in pixels
 * @param y            the enemy's centre, in pixels
 * @param radius       its body's, which the shot passes beside
 * @param cell         the board's cell, in pixels, which the moment is sized by
 * @param fadeProgress {@code 0} when it dodged, {@code 1} fully faded
 */
public record MissMarkDraw(float x, float y, float radius, float cell, float fadeProgress) implements EnemyOverlayDraw {
}
