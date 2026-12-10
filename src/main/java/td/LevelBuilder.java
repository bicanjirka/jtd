package td;

import td.board.BoardGeometry;
import td.cell.CellGrid;
import td.enemy.EnemyCatalog;
import td.level.LevelDefinition;
import td.path.Path;
import td.path.PathBuilder;
import td.path.PathCoverage;
import td.path.Point;
import td.util.GameStartupException;
import td.wave.PathDefinition;
import td.wave.Wave;
import td.wave.WaveContent;
import td.wave.WaveDefinition;
import td.wave.WaveScript;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedSet;

/**
 * Builds the live level a definition describes: its enemies, its paths with their waves, and a grid on which every
 * cell a path covers is unbuildable.
 */
final class LevelBuilder {

    private LevelBuilder() {
    }

    /**
     * @throws GameStartupException when a wave's script does not parse, naming the level, path and wave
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
        int lastRound = pathDefinitions.stream().mapToInt(path -> path.waves().size()).max().orElse(0) - 1;
        for (int pathIndex = 0; pathIndex < pathDefinitions.size(); pathIndex++) {
            PathDefinition pathDefinition = pathDefinitions.get(pathIndex);
            Path path = PathBuilder.build(pathDefinition.corners(), pathDefinition.smoothing(), scale);
            List<Wave> pathWaves = new ArrayList<>();
            List<WaveDefinition> waveDefinitions = pathDefinition.waves();
            for (int round = 0; round < waveDefinitions.size(); round++) {
                WaveDefinition wd = waveDefinitions.get(round);
                // Deterministic per level, path and round across runs and JVMs: String.hashCode is
                // specified by the JLS.
                long scatterSeed = ((long) level.name().hashCode() * 31L + pathIndex) * 31L + round;
                float speedMultiplier = pathDefinition.speedMultiplier();
                WaveContent content;
                try {
                    content = WaveScript.parse(wd.enemies(), catalog);
                } catch (GameStartupException e) {
                    throw new GameStartupException(
                            "Level '" + level.name() + "', path " + (pathIndex + 1) + ", wave " + (round + 1) + ": "
                                    + e.getMessage(), e);
                }
                Wave wave = new Wave(world, content, scatterSeed).withPath(pathIndex, speedMultiplier)
                        .withClearBonus(wd.clearBonus());
                // Nothing is left to buy once the last round is sent, so its kills pay nothing; they still score.
                pathWaves.add(round == lastRound ? wave.withPay(0f) : wave);
            }
            pathRuntimes.add(new PathRuntime(path, pathWaves, pathDefinition.color(), pathDefinition.speedMultiplier()));
        }
        markUnbuildableCells(grid, pathRuntimes, scale);
        return new LoadedLevel(grid, BoardGeometry.of(scale, width, height), pathRuntimes, catalog, level.ground());
    }

    /**
     * Marks unbuildable every cell any path's real geometry covers, not just its authored corners.
     */
    private static void markUnbuildableCells(CellGrid grid, List<PathRuntime> pathRuntimes, int scale) {
        SequencedSet<Point> unbuildable = new LinkedHashSet<>();
        for (PathRuntime pathRuntime : pathRuntimes) {
            unbuildable.addAll(PathCoverage.unbuildableCells(pathRuntime.path().points(), scale, grid.width(), grid.height()));
        }
        for (Point cell : unbuildable) {
            grid.at(cell.x(), cell.y()).setBuildable(false);
        }
    }
}
