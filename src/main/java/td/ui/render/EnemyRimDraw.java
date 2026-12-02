package td.ui.render;

/**
 * A rim along an enemy's edge in the colour of a boon: the strongest it holds, or an ally's aura lighting it.
 *
 * @param held whether it holds the boon, and so shows what the boon does to its walk (a sprinter's streaks, a hastened
 *             after-image); an aura only lights it
 */
public record EnemyRimDraw(EnemyBodyDraw body, MarkerLook boon, float alpha, boolean held) implements EnemyOverlayDraw {
}
