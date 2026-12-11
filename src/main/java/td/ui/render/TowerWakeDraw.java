package td.ui.render;

/**
 * The thread of light that wakes a Beacon a blackout kept out, from ({@code fromX}, {@code fromY}).
 *
 * @param run    how far along it has run, 0 to 1
 * @param flared how far the Beacon is through flaring up, 0 to 1
 */
public record TowerWakeDraw(float fromX, float fromY, float x, float y, float cell, float run, float flared) implements TowerLifeDraw {
}
