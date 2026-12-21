package td.ui.render;

import java.util.List;

/**
 * One breach in the floor: a dark disc of {@code radius} at {@code x}, {@code y} in board pixels, open by
 * {@code open} (0 shut, 1 wide), and the points the taken enemies fall from towards its middle, {@code fall} of the way
 * there (1 gone).
 *
 * @param fallingFrom x and y of each taken enemy where it stood, in pairs
 */
public record BreachDraw(float x, float y, float radius, float open, float fall, List<Float> fallingFrom)
        implements LevelSpellDraw {

    public BreachDraw {
        fallingFrom = List.copyOf(fallingFrom);
    }
}
