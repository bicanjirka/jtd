package td.ui.render;

/** A rim along an enemy's edge in the colour of the strongest boon it holds. */
public record EnemyRimDraw(EnemyBodyDraw body, MarkerLook boon, float alpha) implements EnemyOverlayDraw {
}
