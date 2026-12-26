package td.world;

import td.path.Lane;
import td.path.Path;
import td.path.PathColor;
import td.wave.Wave;

import java.util.List;

/**
 * One lane at runtime: built path, its waves and its colour, travelling together.
 *
 * @param pace what it multiplies the speed of whoever walks it by
 */
public record PathRuntime(Lane lane, List<Wave> waves, PathColor color, float pace) {

    /** A lane with no walls, walked at everyone's own speed. */
    public PathRuntime(Path path, List<Wave> waves, PathColor color) {
        this(Lane.of(path), waves, color, 1f);
    }

    public PathRuntime {
        waves = List.copyOf(waves);
    }

    /** The lane as it runs now. */
    public Path path() {
        return this.lane.path();
    }

    PathRuntime withWaves(List<Wave> waves) {
        return new PathRuntime(this.lane, waves, this.color, this.pace);
    }

    PathRuntime withLane(Lane lane) {
        return new PathRuntime(lane, this.waves, this.color, this.pace);
    }
}
