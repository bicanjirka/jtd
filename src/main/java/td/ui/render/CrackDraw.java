package td.ui.render;

/**
 * The crack in a wall of a lane that may come down, round {@code (x, y)}, and the light that leaks through it.
 *
 * @param towardX which way the light falls, with {@code towardY}: from the wall onto the lane as it comes to the wall
 * @param light   how bright the light is, 1 at its usual
 * @param blow    how far through a blow the wall takes from behind, from 0; 1 when it takes none
 * @param charged how near whoever charges the wall is to bringing it down, 0 to 1, 0 when nobody does: it reddens
 */
public record CrackDraw(float x, float y, int towardX, int towardY, float light, float blow, float charged) {
}
