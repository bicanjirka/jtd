package td.ui.render;

import java.util.List;

/**
 * One breach in the floor, a torn opening of {@code radius} at {@code x}, {@code y} in board pixels, its shape
 * {@code seed}'s, and each step of it from 0 to 1: {@code open} as its cracks run, {@code fall} as the taken go down
 * and the floor gapes after them, {@code shut} from the fall's end to their return as it closes and heals,
 * {@code mouth} how wide the floor stands open where they come back, and {@code rise} as they climb out there.
 *
 * @param falling each taken body where it stood, while it goes down
 * @param rising  each taken body where it walks in again, while the floor there is open; none for a lane that starts
 *                off the board
 * @param cell    a cell, in board pixels
 */
public record BreachDraw(float x, float y, float radius, int seed, float open, float fall, float shut, float mouth,
                         float rise, List<EnemyBodyDraw> falling, List<EnemyBodyDraw> rising, float cell)
        implements LevelSpellDraw {

    public BreachDraw {
        falling = List.copyOf(falling);
        rising = List.copyOf(rising);
    }
}
