package td.ui.render;

/**
 * A Stormcaller's lightning jumping from {@code from} to {@code to}, in pixels, {@code progress} of its way from struck to
 * gone; {@code seed} lays its jags.
 */
public record ArcJumpDraw(float fromX, float fromY, float toX, float toY, float progress, float scale, int seed)
        implements SpellDraw {
}
