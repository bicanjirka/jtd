package td.ui.render;

/**
 * A mortar's spit at its mouth ({@code x}, {@code y}, already lifted to the mouth's top), {@code progress} 0..1 through
 * it: a flash on the shot's first tick, smoke puffing out sideways round the mouth, and smoke rising off it; {@code wind} is the gust's lean there (-1 west, 1 east), which it drifts with.
 */
public record MuzzleBlastDraw(float x, float y, float cellPixels, float progress, float wind) implements TowerMomentDraw {
}
