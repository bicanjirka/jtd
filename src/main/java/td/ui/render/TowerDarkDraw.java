package td.ui.render;

/**
 * The dark over a Beacon a blackout keeps out, at ({@code x}, {@code y}).
 *
 * @param gone how far out it has gone, 0 to 1
 */
public record TowerDarkDraw(float x, float y, float cell, float gone, float seconds) implements TowerLifeDraw {
}
