package td.ui.render;

/**
 * What an enemy's strike at the towers sends to one of them, {@code from} the caster {@code to} the tower, in pixels,
 * {@code progress} of its way from struck to gone; {@code seed} lays its hooks.
 */
public record CasterBoltDraw(float fromX, float fromY, float toX, float toY, float progress, float scale, int seed)
        implements SpellDraw {
}
