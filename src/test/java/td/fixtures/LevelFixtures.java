package td.fixtures;

import td.board.BoardGeometry;
import td.level.LevelDefinition;
import td.path.Path;
import td.path.PathColor;
import td.path.Point;
import td.path.Vec2;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Test levels shared across engine tests, so a change to {@link LevelDefinition} touches one file.
 */
public final class LevelFixtures {

    /** A straight path along row 2. */
    public static final List<Point> STRAIGHT_PATH = List.of(new Point(0, 2), new Point(4, 2));

    /** Cells a side of the board {@link #lanes} lays, more than any test's lanes cross. */
    private static final int LANES_BOARD_CELLS = 200;

    private LevelFixtures() {
    }

    /** A loaded level of these pixel-space lanes on cells of {@code cell} pixels, with an empty catalogue. */
    public static LoadedLevel lanes(int cell, Path... lanes) {
        LoadedLevel none = LoadedLevel.none();
        return new LoadedLevel(none.cells(), BoardGeometry.of(cell, LANES_BOARD_CELLS, LANES_BOARD_CELLS),
                Arrays.stream(lanes).map(lane -> new PathRuntime(lane, List.of(), PathColor.DEFAULT)).toList(), none.catalog());
    }

    /** A level with no waves. */
    public static LevelDefinition level(String name, int width, int height) {
        return LevelDefinition.of(name, width, height, List.of(PathDefinition.of(STRAIGHT_PATH)), List.of());
    }

    /** A one-lane level: each round names one script. */
    public static LevelDefinition levelWith(List<RoundDefinition> rounds, int startingCredits) {
        return LevelDefinition.of("Test Level", 5, 5, List.of(PathDefinition.of(STRAIGHT_PATH)), rounds)
                .withStartingCredits(startingCredits);
    }

    /** A one-lane level: each round names one script. */
    public static LevelDefinition biggerLevelWith(List<RoundDefinition> rounds, int startingCredits) {
        return LevelDefinition.of("Bigger Level", 20, 15, List.of(PathDefinition.of(STRAIGHT_PATH)), rounds)
                .withStartingCredits(startingCredits);
    }

    /**
     * Path A along row 2 and path B along row 5, far enough apart that no tower covering one
     * reaches the other; each round names A's script, then B's.
     */
    public static LevelDefinition twoPathLevelWith(List<RoundDefinition> rounds) {
        return LevelDefinition.of("Two-Path Test Level", 5, 7,
                List.of(PathDefinition.of(STRAIGHT_PATH), PathDefinition.of(List.of(new Point(0, 5), new Point(4, 5)))),
                rounds);
    }

    /** A straight pixel-space path along {@code y = scale/2} through the given cell columns. */
    public static Path straightPath(int scale, int... xCoords) {
        List<Vec2> points = new ArrayList<>();
        for (int x : xCoords) {
            points.add(new Vec2(x * scale + (scale / 2), scale / 2));
        }
        return new Path(points);
    }
}
