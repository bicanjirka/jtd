package td.ui.render;

/**
 * A Beacon's light that Lightfall threw: standing round ({@code x}, {@code y}) out to {@code radius} board pixels,
 * thrown from its lantern at ({@code lanternX}, {@code lanternY}); {@code landed} 0..1 of the way through its landing,
 * {@code left} 0..1 of its time still to run, {@code out} 0..1 of the way through going out.
 */
public record ThrownLightDraw(float x, float y, float radius, float lanternX, float lanternY, float landed, float left,
                              float out) implements TowerLifeDraw {
}
