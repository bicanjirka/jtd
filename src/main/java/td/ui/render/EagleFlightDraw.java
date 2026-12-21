package td.ui.render;

/**
 * A Moonstone's eagles out on its spell, side by side over ({@code x}, {@code y}) on the ground, facing {@code heading}
 * (radians, 0 east, y down); {@code grown} 0..1 is how far they have grown from their size in the flock to their size
 * over their enemy. While {@code carrying} they hold up the enemy standing there between them. {@code cellPixels} is a
 * cell; they beat their wings on the wall clock, {@code seconds}.
 */
public record EagleFlightDraw(float x, float y, float heading, float grown, boolean carrying, float cellPixels,
                              float seconds) implements TowerLifeDraw {
}
