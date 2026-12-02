package td.ui.render;

/**
 * A puff of steam let off at the foot of a mortar's pump ({@code x}, {@code y}, already lifted), {@code progress} 0..1
 * through it: as the pump ends, and now and then while it waits cocked; {@code wind} is the gust's lean there (-1 west, 1 east), which it drifts with.
 */
public record PumpSteamDraw(float x, float y, float cellPixels, float progress, float wind) implements TowerMomentDraw {
}
