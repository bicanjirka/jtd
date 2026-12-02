package td.ui.render;

/**
 * An enemy caught in fire, {@code heat} 0 to 1, the fire coming from {@code fromX, fromY}; {@code soul} for soulfire,
 * {@code licks} when flames lick up its sides.
 */
public record EnemyHeatDraw(EnemyBodyDraw body, float heat, float fromX, float fromY, boolean soul, boolean licks)
        implements EnemyOverlayDraw {
}
