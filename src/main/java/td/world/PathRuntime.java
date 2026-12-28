package td.world;

import td.path.Lane;
import td.path.Path;
import td.path.PathColor;

/**
 * One lane at runtime: built path and its colour, travelling together. What it sends is the level's, round by round.
 *
 * @param pace what it multiplies the speed of whoever walks it by
 */
public record PathRuntime(Lane lane, PathColor color, float pace) {

    /** A lane with no walls, walked at everyone's own speed. */
    public PathRuntime(Path path, PathColor color) {
        this(Lane.of(path), color, 1f);
    }

    /** The lane as it runs now. */
    public Path path() {
        return this.lane.path();
    }

    PathRuntime withLane(Lane lane) {
        return new PathRuntime(lane, this.color, this.pace);
    }
}
