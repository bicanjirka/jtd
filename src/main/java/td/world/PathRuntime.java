package td.world;

import td.path.Path;
import td.path.PathColor;
import td.wave.Wave;

import java.util.List;

/**
 * One lane at runtime: built path, its waves and its colour, travelling together.
 *
 * @param pace what it multiplies the speed of whoever walks it by
 */
public record PathRuntime(Path path, List<Wave> waves, PathColor color, float pace) {

    /** A lane walked at everyone's own speed. */
    public PathRuntime(Path path, List<Wave> waves, PathColor color) {
        this(path, waves, color, 1f);
    }

    public PathRuntime {
        waves = List.copyOf(waves);
    }
}
