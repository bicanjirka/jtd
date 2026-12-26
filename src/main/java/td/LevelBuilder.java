package td;

import td.board.BoardGeometry;
import td.cell.CellGrid;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.StandRule;
import td.level.LevelDefinition;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.PathBuilder;
import td.path.PathCoverage;
import td.path.Point;
import td.path.Vec2;
import td.util.GameStartupException;
import td.wave.PathDefinition;
import td.wave.PayShares;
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

        List<PathRuntime> lanes = new ArrayList<>();
        for (int lane = 0; lane < level.paths().size(); lane++) {
            PathDefinition path = level.paths().get(lane);
            Lane walled = withShortcuts(Lane.of(PathBuilder.build(path.corners(), path.smoothing(), scale)), path.shortcuts(), scale,
                    "Level '" + level.name() + "', lane " + (lane + 1));
            lanes.add(new PathRuntime(walled, List.of(), path.color(), path.speedMultiplier()));
        }
        markUnbuildableCells(grid, lanes, scale);
        LoadedLevel unsent = new LoadedLevel(grid, BoardGeometry.of(scale, width, height), lanes, catalog)
                .withGround(level.ground()).withStartingLives(level.startingLives()).withSpells(level.spells());
        return unsent.withWaves(waves(level, world, unsent));
    }

    /**
     * Why {@code level} could not be loaded, in a few words, naming the round, the lane and the word where a script is at
     * fault; empty if it could.
     * Nothing in play changes: rounds typed or edited while the game runs are asked about here first.
     */
    static Optional<String> faultOf(LevelDefinition level, GameWorld world) {
        try {
            build(level, world);
            return Optional.empty();
        } catch (GameStartupException e) {
            return Optional.of(e.getMessage());
        }
    }

    /**
     * The waves {@code level}'s rounds send down the lanes of {@code installed}, as many of them as the level has: lane by
     * lane, each lane's in the order of the rounds. Its enemies are {@code installed}'s; what a fight has done to the lanes
     * plays no part.
     *
     * @throws GameStartupException when a script does not parse or an enemy is to stand where its lane does not run, naming
     *     the level, round and lane
     */
    static List<List<Wave>> waves(LevelDefinition level, GameWorld world, LoadedLevel installed) {
        List<List<WaveContent>> contents = contents(level, installed);
        List<List<Wave>> byLane = new ArrayList<>();
        for (int lane = 0; lane < level.paths().size(); lane++) {
            List<Wave> waves = new ArrayList<>();
            for (int round = 0; round < contents.size(); round++) {
                waves.add(wave(level, world, contents.get(round), round, lane));
            }
            byLane.add(waves);
        }
        return byLane;
    }

    /** What round {@code round} sends down lane {@code lane}, of all its {@code lanes} hold. */
    private static Wave wave(LevelDefinition level, GameWorld world, List<WaveContent> lanes, int round, int lane) {
        // Deterministic per level, lane and round across runs and JVMs: String.hashCode is
        // specified by the JLS.
        long scatterSeed = ((long) level.name().hashCode() * 31L + lane) * 31L + round;
        int worth = lanes.stream().mapToInt(WaveContent::bounty).sum();
        int before = lanes.subList(0, lane).stream().mapToInt(WaveContent::bounty).sum();
        // Nothing is left to buy once the last round is sent, so its kills pay nothing; they still score.
        Optional<PayShares> shares = round == level.rounds().size() - 1 ? Optional.of(PayShares.of(0, worth))
                : level.rounds().get(round).shares(worth);
        // The round's bonus rides on its first lane's wave: a round pays what its waves add up to.
        int clearBonus = lane == 0 ? shares.map(PayShares::clearBonus).orElse(0) : 0;
        Wave wave = new Wave(world, lanes.get(lane), scatterSeed).withPath(lane, level.paths().get(lane).speedMultiplier())
                .withClearBonus(clearBonus);
        return shares.map(all -> wave.sharing(all.after(before))).orElse(wave);
    }

    /**
     * Every round's wave scripts parsed, one per lane in the order of the lanes: what a round's enemies are worth is known
     * before any of its waves is built.
     */
    private static List<List<WaveContent>> contents(LevelDefinition level, LoadedLevel installed) {
        int scale = installed.board().scale();
        List<Optional<ArcLengthPath>> authored = installed.paths().stream().map(path -> path.lane().whole().forward().course()).toList();
        List<List<WaveContent>> rounds = new ArrayList<>();
        for (int round = 0; round < level.rounds().size(); round++) {
            List<WaveContent> lanes = new ArrayList<>();
            for (int lane = 0; lane < level.paths().size(); lane++) {
                try {
                    WaveContent content = content(level.rounds().get(round).lane(lane), installed.catalog());
                    authored.get(lane).ifPresent(course -> checkStands(content, course, scale));
                    lanes.add(content);
                } catch (GameStartupException e) {
                    throw new GameStartupException(
                            "Level '" + level.name() + "', round " + (round + 1) + ", lane " + (lane + 1) + ": "
                                    + e.getMessage(), e);
                }
            }
            rounds.add(lanes);
        }
        return rounds;
    }

    private static WaveContent content(String script, EnemyCatalog catalog) {
        WaveScript.Read read = WaveScript.read(script, catalog);
        return read.content().orElseThrow(() -> unreadable(script, read.fault().orElseThrow()));
    }

    /** Says in a few words what is wrong with which word; its cause has the script and all that could stand there. */
    private static GameStartupException unreadable(String script, WaveScript.Fault fault) {
        String word = "'" + script.substring(fault.start(), fault.end()) + "'";
        String at = fault.start() == fault.end() || fault.problem().contains(word) ? "" : "at " + word + ": ";
        return new GameStartupException(at + fault.problem(), new GameStartupException(fault.whole()));
    }

    /** An enemy sent down a lane that stands somewhere on it has to come through there. */
    private static void checkStands(WaveContent sent, ArcLengthPath lane, int scale) {
        for (EnemyDefinition enemy : sent.enemySet()) {
            enemy.fight().mechanic(StandRule.class).flatMap(stand -> stand.placeOff(lane, scale)).ifPresent(place -> {
                throw new GameStartupException("'" + enemy.id() + "' is to stand at cell " + place.x() + ", " + place.y()
                        + ", which this lane does not run through");
            });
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
