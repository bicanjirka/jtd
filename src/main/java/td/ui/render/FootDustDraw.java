package td.ui.render;

/**
 * The dust a Strider of {@code tier} at ({@code centerX}, {@code centerY}) kicks up at every foot as it slams down,
 * {@code progress} 0..1 through it; {@code wind} is the gust's lean there (-1 west, 1 east), which it drifts with.
 */
public record FootDustDraw(int tier, float centerX, float centerY, float cellPixels, float progress, float wind)
        implements TowerMomentDraw {
}
