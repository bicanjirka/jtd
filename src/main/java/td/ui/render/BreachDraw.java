package td.ui.render;

import java.util.List;

/**
 * One breach in the floor, a crust shattered over {@code radius} round {@code x}, {@code y} in board pixels, its shape
 * {@code seed}'s, and each step of it from 0 to 1: {@code crack} as the cracks run out over all of it, {@code fall} as the
 * crust drops and the taken are dragged down the middle, {@code grow} as new crust closes the hole from its rim inward,
 * {@code fade} as that sinks back into the floor, {@code mouth} how wide the floor stands open where they come back, and
 * {@code rise} as they climb out there.
 *
 * @param opened  whether the ground it breaks is one its level has opened, which burns in another light
 * @param falling each taken body where it stood, until it is gone
 * @param rising  each taken body where it walks in again, while the floor there is open; none for a lane that starts
 *                off the board
 * @param cell    a cell, in board pixels
 */
public record BreachDraw(float x, float y, float radius, int seed, float crack, float fall, float grow, float fade,
                         float mouth, float rise, boolean opened, List<EnemyBodyDraw> falling, List<EnemyBodyDraw> rising, float cell)
        implements LevelSpellDraw {

    public BreachDraw {
        falling = List.copyOf(falling);
        rising = List.copyOf(rising);
    }
}
