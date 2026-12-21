package td;

import td.board.BoardGeometry;
import td.cell.CellGrid;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.StandRule;
import td.level.LevelDefinition;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Path;
import td.path.PathBuilder;
import td.path.PathCoverage;
import td.path.Point;
import td.path.Vec2;
import td.util.GameStartupException;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.wave.ShortcutDefinition;
import td.wave.Wave;
import td.wave.WaveContent;
import td.wave.WaveScript;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.stream.Stream;

/**
 * Builds the live level a definition describes: its enemies, its paths with their waves, and a grid on which every
 * cell a path covers is unbuildable.
 */
final class LevelBuilder {

    private LevelBuilder() {
    }

    /**
     * @throws GameStartupException when a wave's script does not parse, naming the level, round and lane, or an enemy is
     *     to stand where its lane does not run
     */
    static LoadedLevel build(LevelDefinition level, GameWorld world) {
        int width = level.width();
        int height = level.height();
        int scale = world.getBoard().scale();
        CellGrid grid = CellGrid.of(width, height, scale);
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        level.customEnemies().forEach(catalog::register);
        level.customRankedEnemies().forEach(catalog::register);

        List<PathRuntime> pathRuntimes = new ArrayList<>();
        List<PathDefinition> pathDefinitions = level.paths();
        List<RoundDefinition> rounds = level.rounds();
        int lastRound = rounds.size() - 1;
        for (int pathIndex = 0; pathIndex < pathDefinitions.size(); pathIndex++) {
            PathDefinition pathDefinition = pathDefinitions.get(pathIndex);
            Path path = PathBuilder.build(pathDefinition.corners(), pathDefinition.smoothing(), scale);
            List<Wave> pathWaves = new ArrayList<>();
            for (int round = 0; round < rounds.size(); round++) {
                RoundDefinition rd = rounds.get(round);
                // Deterministic per level, path and round across runs and JVMs: String.hashCode is
                // specified by the JLS.
                long scatterSeed = ((long) level.name().hashCode() * 31L + pathIndex) * 31L + round;
                float speedMultiplier = pathDefinition.speedMultiplier();
                WaveContent content;
                try {
                    content = WaveScript.parse(rd.lane(pathIndex), catalog);
                } catch (GameStartupException e) {
                    throw new GameStartupException(
                            "Level '" + level.name() + "', round " + (round + 1) + ", lane " + (pathIndex + 1) + ": "
                                    + e.getMessage(), e);
                }
                // The round's bonus rides on its first lane's wave: a round pays what its waves add up to.
                int clearBonus = pathIndex == 0 ? rd.clearBonus() : 0;
                Wave wave = new Wave(world, content, scatterSeed).withPath(pathIndex, speedMultiplier)
                        .withClearBonus(clearBonus);
                // Nothing is left to buy once the last round is sent, so its kills pay nothing; they still score.
                pathWaves.add(round == lastRound ? wave.withPay(0f) : wave);
            }
            Lane lane = withShortcuts(Lane.of(path), pathDefinition.shortcuts(), scale, pathName(level, pathIndex));
            checkStands(lane, pathWaves, scale, pathName(level, pathIndex));
            pathRuntimes.add(new PathRuntime(lane, pathWaves, pathDefinition.color(), pathDefinition.speedMultiplier()));
        }
        markUnbuildableCells(grid, pathRuntimes, scale);
        return new LoadedLevel(grid, BoardGeometry.of(scale, width, height), pathRuntimes, catalog)
                .withGround(level.ground()).withStartingLives(level.startingLives()).withSpells(level.spells());
    }

    private static String pathName(LevelDefinition level, int pathIndex) {
        return "Level '" + level.name() + "', path " + (pathIndex + 1);
    }

    /** An enemy sent down {@code lane} that stands somewhere on it has to come through there. */
    private static void checkStands(Lane lane, List<Wave> waves, int scale, String name) {
        for (Wave wave : waves) {
            for (EnemyDefinition enemy : wave.enemySet()) {
                enemy.fight().mechanic(StandRule.class)
                        .flatMap(stand -> lane.course().flatMap(course -> stand.placeOff(course, scale)))
                        .ifPresent(place -> {
                            throw new GameStartupException(name + ": " + enemy.id() + " is to stand at " + place + ", which is not on it");
                        });
            }
        }
    }

    /** {@code lane} with {@code shortcuts} barred, each from the middle of one cell to the middle of the other. */
    private static Lane withShortcuts(Lane lane, List<ShortcutDefinition> shortcuts, int scale, String name) {
        Lane built = lane;
        for (ShortcutDefinition shortcut : shortcuts) {
            double[] ends = Stream.of(shortcut.from(), shortcut.to())
                    .flatMap(cell -> along(lane, cell.centre(scale), scale).stream()).mapToDouble(Double::doubleValue).toArray();
            if (ends.length < 2 || ends[0] <= 0 || ends[1] <= ends[0]) {
                throw new GameStartupException(name + ": no shortcut along it from " + shortcut.from() + " to " + shortcut.to());
            }
            built = built.withShortcut(ends[0], ends[1]);
        }
        return built;
    }

    /** How far along {@code lane} a cell's middle is, and short of its end; empty for a cell that is not on it. */
    private static Optional<Double> along(Lane lane, Vec2 middle, int scale) {
        return lane.course().flatMap(course -> Optional.of(course.nearest(middle.x(), middle.y()))
                .filter(nearest -> nearest.distance() < scale / 2.0 && nearest.along() < course.totalLength())
                .map(ArcLengthPath.Nearest::along));
    }

    /**
     * Marks unbuildable every cell any path's real geometry covers, not just its authored corners, whichever walls are
     * down.
     */
    private static void markUnbuildableCells(CellGrid grid, List<PathRuntime> pathRuntimes, int scale) {
        SequencedSet<Point> unbuildable = new LinkedHashSet<>();
        for (PathRuntime pathRuntime : pathRuntimes) {
            Stream.concat(Stream.of(pathRuntime.lane().authored().points()),
                            pathRuntime.lane().shortcuts().stream().map(shortcut -> List.of(shortcut.near(), shortcut.far())))
                    .forEach(line -> unbuildable.addAll(PathCoverage.unbuildableCells(line, scale, grid.width(), grid.height())));
        }
        for (Point cell : unbuildable) {
            grid.at(cell.x(), cell.y()).setBuildable(false);
        }
    }
}
