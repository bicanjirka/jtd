package td.ui.render;

/**
 * A bullet of {@code round} on its way from ({@code fromX}, {@code fromY}) to ({@code toX}, {@code toY}) and the streak it
 * leaves, which hangs on a moment after it has landed: {@code age} ticks after it was fired, its flight {@code flight} ticks
 * long. A ricochet's path bows {@code bow} of its length to one side, a straight shot's not at all. The streak of one that
 * landed as a crit burns white.
 */
public record BulletDraw(BulletRound round, float fromX, float fromY, float toX, float toY, float bow, float age,
                         float flight, boolean critical, float cellPixels) implements RifleShotDraw {
}
