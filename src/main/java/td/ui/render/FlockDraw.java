package td.ui.render;

import java.util.List;

/**
 * The birds of {@code look} circling an Aerie's top at ({@code centerX}, {@code centerY}), {@code count} of them;
 * {@code cellPixels} is a cell's size on the board. They circle on the wall clock ({@code seconds}) and come and go on
 * the tick clock: {@code arrived} 0..1 is how far the flock has come in since its tower was placed. {@code seed} keeps
 * one tower's birds flying their own way. {@code wind} is the gust's lean there (-1 west, 1 east), which carries them
 * and bends a beating bird's heading. {@code perched} 0..1 is how far they have come down to sit on {@code perches},
 * a bird to each, in order.
 */
public record FlockDraw(FlockLook look, int count, float centerX, float centerY, float cellPixels, float seconds,
                        int seed, float arrived, float wind, float perched, List<Perch> perches)
        implements TowerLifeDraw {

    public FlockDraw {
        perches = List.copyOf(perches);
    }

    /** Birds that only fly, as a spell's: none of them sits. */
    public static FlockDraw flying(FlockLook look, int count, float centerX, float centerY, float cellPixels,
            float seconds, int seed, float wind) {
        return new FlockDraw(look, count, centerX, centerY, cellPixels, seconds, seed, 1f, wind, 0f, List.of());
    }

    /**
     * Where a bird sits, in board pixels: its feet at ({@code x}, {@code y}), the ground under it at row {@code floor},
     * facing {@code right} or left.
     */
    public record Perch(float x, float y, float floor, boolean right) {
    }
}
