package td.ui.render;

/**
 * A mortar's spit at its mouth ({@code x}, {@code y}, already lifted to the mouth's top), of a barrel {@code wide}
 * cells round, {@code progress} 0..1 through it: a crown of fire, and wisps of smoke rolling out round the mouth;
 * {@code wind} is the gust's lean there (-1 west, 1 east), which they drift with.
 */
public record MuzzleBlastDraw(float x, float y, float cellPixels, float wide, float progress, float wind)
        implements TowerMomentDraw {
}
