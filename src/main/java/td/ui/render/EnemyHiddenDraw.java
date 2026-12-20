package td.ui.render;

/**
 * The outline of an enemy that others or a tower stand before, seen through them, so it can still be found and counted.
 *
 * @param standing the body as it stands at rest, so the outline holds still while the body behind it walks
 * @param strength how far it shows, {@code 1} where hardly anything is left of the body itself
 * @param through  how much of the cover is a boss or a tower, over whose colours the line needs a dark one under it
 */
public record EnemyHiddenDraw(EnemyBodyDraw standing, float strength, float through) implements EnemyOverlayDraw {
}
