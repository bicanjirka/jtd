package td.ui.render;

/** The mark round the enemy the player points out to a Beacon's Spotlight, its body {@code radius} board pixels. */
public record PointedOutDraw(float x, float y, float radius) implements TowerEffectDraw {
}
