package td.ui.render;

/**
 * An enemy in a Beacon's light, standing at {@code x, y} with a body of {@code radius} board pixels: {@code light}
 * (0..1) is how far inside the edge it stands, {@code toward} the direction on the ground from the enemy to the Beacon,
 * in radians.
 */
public record LitEnemyDraw(float x, float y, float radius, float light, float toward) implements TowerEffectDraw {
}
