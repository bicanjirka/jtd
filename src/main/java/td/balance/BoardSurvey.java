package td.balance;

import td.GameEngine;
import td.cell.CellGrid;
import td.economy.EconomyDelta;
import td.level.LevelDefinition;
import td.path.PathSamples;
import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.util.RandomSource;
import td.world.GameHost;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * A level's board as a player sizes it up before building: the buildable cells, the paths sampled along their
 * length, each tower type's reach, and how much path each cell would put in that reach. Immutable once built,
 * so every play of the level shares one.
 * <p>
 * The paths are those of one round, the level's first unless {@link #inRound} says another: a level's lanes follow its
 * rounds, and a player builds for the roads of the round that comes.
 */
public final class BoardSurvey {

    private final LevelDefinition level;
    private final int scale;
    private final List<Point> buildable;
    private final Map<TowerFactory.Type, Float> reach;
    /** The lanes of each round, counted from 0, measured: the same for rounds played on the same lanes. */
    private final List<Roads> rounds;
    private final Roads roads;

    /**
     * One round's lanes as a survey measures them.
     *
     * @param coverage for each tower type and buildable cell, the pixels of path in its reach
     */
    private record Roads(PathSamples samples, Map<TowerFactory.Type, Map<Point, Double>> coverage) {

        private static Roads of(PathSamples samples, List<Point> buildable, int scale, Map<TowerFactory.Type, Float> reach) {
            Map<TowerFactory.Type, Map<Point, Double>> byType = new EnumMap<>(TowerFactory.Type.class);
            for (TowerFactory.Type type : TowerFactory.Type.values()) {
                Map<Point, Double> cells = new LinkedHashMap<>();
                for (Point cell : buildable) {
                    cells.put(cell, samples.within(cell.centre(scale), reach.get(type)));
                }
                byType.put(type, Collections.unmodifiableMap(cells));
            }
            return new Roads(samples, Collections.unmodifiableMap(byType));
        }
    }

    private BoardSurvey(LevelDefinition level, int scale, List<Point> buildable, Map<TowerFactory.Type, Float> reach,
                        List<Roads> rounds, Roads roads) {
        this.level = level;
        this.scale = scale;
        this.buildable = buildable;
        this.reach = reach;
        this.rounds = rounds;
        this.roads = roads;
    }

    /** Surveys {@code level} on a throwaway engine. */
    public static BoardSurvey of(LevelDefinition level) {
        GameEngine engine = GameEngine.housePlayed(GameHost.noOp(), RandomSource.seeded(0));
        engine.loadLevel(level);
        int scale = engine.getGameWorld().getBoard().scale();
        CellGrid grid = engine.cells();
        List<Point> buildable = new ArrayList<>();
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                if (grid.at(x, y).buildable()) {
                    buildable.add(new Point(x, y));
                }
            }
        }
        LoadedLevel loaded = engine.getGameWorld().level();
        engine.getGameWorld().economy().apply(EconomyDelta.credits(1_000_000));
        Map<TowerFactory.Type, Float> reach = new EnumMap<>(TowerFactory.Type.class);
        int next = 0;
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            Point cell = buildable.get(next++);
            Tower tower = Turn.place(engine, type, cell).orElseThrow();
            reach.put(type, tower.getRangeReal());
        }
        Map<List<PathRuntime>, Roads> measured = new LinkedHashMap<>();
        List<Roads> rounds = IntStream.range(0, Math.max(1, loaded.waveCount())).mapToObj(round -> measured.computeIfAbsent(
                loaded.lanesAt(round), lanes -> Roads.of(PathSamples.of(lanes.stream().map(PathRuntime::path).toList(),
                        loaded.board().pixelWidth(), loaded.board().pixelHeight()), buildable, scale, reach))).toList();
        return new BoardSurvey(level, scale, List.copyOf(buildable), Collections.unmodifiableMap(new EnumMap<>(reach)), rounds,
                rounds.getFirst());
    }

    /**
     * This survey of the lanes the level has once {@code roundsPast} rounds are past: those of the round that comes
     * then, and of its last once all are. This one where they are the lanes it measures already.
     */
    public BoardSurvey inRound(int roundsPast) {
        Roads then = this.rounds.get(Math.clamp(roundsPast, 0, this.rounds.size() - 1));
        return then == this.roads ? this : new BoardSurvey(this.level, this.scale, this.buildable, this.reach, this.rounds, then);
    }

    public LevelDefinition level() {
        return this.level;
    }

    /** Pixels per cell. */
    public int scale() {
        return this.scale;
    }

    /** Every cell a tower may stand on before anything is built. */
    public List<Point> buildable() {
        return this.buildable;
    }

    /** How many paths the round it measures is played on. */
    public int pathCount() {
        return this.roads.samples().pathCount();
    }

    /** {@code type}'s reach in pixels, unbuffed. */
    public float reach(TowerFactory.Type type) {
        return this.reach.get(type);
    }

    /** Pixels of path, every path counted, within {@code type}'s reach of {@code cell}. */
    public double coverage(TowerFactory.Type type, Point cell) {
        return this.roads.coverage().get(type).getOrDefault(cell, 0.0);
    }

    /** Pixels of path {@code pathIndex} within {@code radius} pixels of {@code cell}'s centre. */
    public double pathWithin(Point cell, double radius, int pathIndex) {
        return this.roads.samples().within(cell.centre(this.scale), radius, pathIndex);
    }
}
