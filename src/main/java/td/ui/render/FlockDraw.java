package td.ui.render;

/**
 * The birds of {@code look} circling an Aerie's top at ({@code centerX}, {@code centerY}), {@code count} of them;
 * {@code cellPixels} is a cell's size on the board. They circle on the wall clock ({@code seconds}) and come and go on
 * the tick clock: {@code arrived} 0..1 is how far the flock has come in since its tower was placed. {@code seed} keeps
 * one tower's birds flying their own way. {@code wind} is the gust's lean there (-1 west, 1 east), which carries them
 * and bends a beating bird's heading.
 */
public record FlockDraw(FlockLook look, int count, float centerX, float centerY, float cellPixels, float seconds,
                        int seed, float arrived, float wind) implements TowerLifeDraw {
}
