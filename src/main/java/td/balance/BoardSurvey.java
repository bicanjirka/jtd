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
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A level's board as a player sizes it up before building: the buildable cells, the paths sampled along their
 * length, each tower type's reach, and how much path each cell would put in that reach. Immutable once built,
 * so every play of the level shares one.
 */
public final class BoardSurvey {

    private final LevelDefinition level;
    private final int scale;
    private final List<Point> buildable;
    private final PathSamples samples;
    private final Map<TowerFactory.Type, Float> reach;
    private final Map<TowerFactory.Type, Map<Point, Double>> coverage;

    private BoardSurvey(LevelDefinition level, int scale, List<Point> buildable, PathSamples samples,
                        Map<TowerFactory.Type, Float> reach) {
        this.level = level;
        this.scale = scale;
        this.buildable = List.copyOf(buildable);
        this.samples = samples;
        this.reach = Collections.unmodifiableMap(new EnumMap<>(reach));
        Map<TowerFactory.Type, Map<Point, Double>> byType = new EnumMap<>(TowerFactory.Type.class);
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            Map<Point, Double> cells = new LinkedHashMap<>();
            for (Point cell : this.buildable) {
                cells.put(cell, samples.within(cell.centre(scale), this.reach.get(type)));
            }
            byType.put(type, Collections.unmodifiableMap(cells));
        }
        this.coverage = Collections.unmodifiableMap(byType);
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
        PathSamples samples = PathSamples.of(engine.getGameWorld().level().paths().stream().map(PathRuntime::path).toList(),
                engine.getGameWorld().getBoard().pixelWidth(), engine.getGameWorld().getBoard().pixelHeight());
        engine.getGameWorld().economy().apply(EconomyDelta.credits(1_000_000));
        Map<TowerFactory.Type, Float> reach = new EnumMap<>(TowerFactory.Type.class);
        int next = 0;
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            Point cell = buildable.get(next++);
            Tower tower = Turn.place(engine, type, cell).orElseThrow();
            reach.put(type, tower.getRangeReal());
        }
        return new BoardSurvey(level, scale, buildable, samples, reach);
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

    /** How many paths the level has. */
    public int pathCount() {
        return this.samples.pathCount();
    }

    /** {@code type}'s reach in pixels, unbuffed. */
    public float reach(TowerFactory.Type type) {
        return this.reach.get(type);
    }

    /** Pixels of path, every path counted, within {@code type}'s reach of {@code cell}. */
    public double coverage(TowerFactory.Type type, Point cell) {
        return this.coverage.get(type).getOrDefault(cell, 0.0);
    }

    /** Pixels of path {@code pathIndex} within {@code radius} pixels of {@code cell}'s centre. */
    public double pathWithin(Point cell, double radius, int pathIndex) {
        return this.samples.within(cell.centre(this.scale), radius, pathIndex);
    }
}
