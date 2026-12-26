package td.world;

import td.board.BoardGeometry;
import td.board.BoardGround;
import td.cell.CellGrid;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.path.Lane;
import td.path.Path;
import td.path.PathColor;
import td.spell.LevelSpellSet;
import td.wave.Wave;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * Everything a level install replaces, as one immutable value published through
 * {@link GameWorld#level()}. The parts are correlated: the board describes the grid, and the paths
 * marked its unbuildable cells.
 * <p>
 * Every path has the same number of waves, so {@link #waveCount()} is one round count and
 * {@link #wavesAt(int)} is everything round N starts. {@link #none()} means no level is loaded.
 */
public record LoadedLevel(CellGrid cells, BoardGeometry board, List<PathRuntime> paths, EnemyCatalog catalog,
                          BoardGround ground, int startingLives, LevelSpellSet spells) {

    /** Copies the list, so the caller cannot change it after publication. */
    public LoadedLevel {
        paths = List.copyOf(paths);
    }

    /**
     * On a plain ground, with no lives and no spells of its own: {@link #withGround}, {@link #withStartingLives} and
     * {@link #withSpells} say otherwise.
     */
    public LoadedLevel(CellGrid cells, BoardGeometry board, List<PathRuntime> paths, EnemyCatalog catalog) {
        this(cells, board, paths, catalog, BoardGround.plain(), 0, LevelSpellSet.none());
    }

    /** Fresh each call: a catalog takes registrations, so no two worlds may share one. */
    public static LoadedLevel none() {
        // One degenerate path rather than none, so laneAt(0) resolves before any level loads.
        return new LoadedLevel(CellGrid.empty(), BoardGeometry.empty(),
                List.of(new PathRuntime(new Path(List.of()), List.of(), PathColor.DEFAULT)), EnemyCatalog.builtIn());
    }

    public boolean isLoaded() {
        return this.cells.isLoaded();
    }

    public int pathCount() {
        return this.paths.size();
    }

    public Lane laneAt(int pathIndex) {
        return this.paths.get(pathIndex).lane();
    }

    /** Rounds in this level; {@code 0} for {@link #none()}. */
    public int waveCount() {
        return this.paths.isEmpty() ? 0 : this.paths.getFirst().waves().size();
    }

    /**
     * Every path's wave at {@code round}, in path order.
     *
     * @throws IndexOutOfBoundsException for a missing round
     */
    public List<Wave> wavesAt(int round) {
        return this.paths.stream().map(pathRuntime -> pathRuntime.waves().get(round)).toList();
    }

    /** The highest rank round {@code round} sends down any path. */
    public Rank highestRankAt(int round) {
        return this.wavesAt(round).stream().map(Wave::highestRank).max(Comparator.naturalOrder()).orElse(Rank.GRUNT);
    }

    /** What round {@code round} pays when it clears with no enemy leaked: every path's wave adds its own. */
    public int clearBonusAt(int round) {
        return this.wavesAt(round).stream().mapToInt(Wave::clearBonus).sum();
    }

    /** What every enemy round {@code round} sends down any path pays when killed. */
    public int bountyAt(int round) {
        return this.wavesAt(round).stream().mapToInt(Wave::bounty).sum();
    }

    /** The prices of every enemy round {@code round} sends down any path together, whatever the round is set to pay. */
    public int worthAt(int round) {
        return this.wavesAt(round).stream().mapToInt(Wave::worth).sum();
    }

    /** This level with one wave-less path replacing all others, for previews and tests. */
    public LoadedLevel withSinglePath(Path path) {
        return new LoadedLevel(this.cells, this.board, List.of(new PathRuntime(path, List.of(), PathColor.DEFAULT)),
                this.catalog, this.ground, this.startingLives, this.spells);
    }

    /**
     * This level sending other waves down the same lanes, which stay as a fight left them.
     *
     * @param byLane each lane's waves, one per round and as many for each lane
     */
    public LoadedLevel withWaves(List<List<Wave>> byLane) {
        if (byLane.size() != this.paths.size()) {
            throw new IllegalArgumentException("Waves for " + byLane.size() + " lanes, not " + this.paths.size());
        }
        return new LoadedLevel(this.cells, this.board,
                IntStream.range(0, byLane.size()).mapToObj(lane -> this.paths.get(lane).withWaves(byLane.get(lane))).toList(),
                this.catalog, this.ground, this.startingLives, this.spells);
    }

    /** This level with lane {@code pathIndex} running as {@code lane} does; this one if it already does. */
    public LoadedLevel withLane(int pathIndex, Lane lane) {
        if (this.paths.get(pathIndex).lane() == lane) {
            return this;
        }
        List<PathRuntime> changed = new ArrayList<>(this.paths);
        changed.set(pathIndex, this.paths.get(pathIndex).withLane(lane));
        return new LoadedLevel(this.cells, this.board, changed, this.catalog, this.ground, this.startingLives, this.spells);
    }

    /** This level with every lane running as {@code change} makes it; this one if no lane changes, so nothing is republished for it. */
    public LoadedLevel withEveryLane(UnaryOperator<Lane> change) {
        List<Lane> lanes = this.paths.stream().map(path -> change.apply(path.lane())).toList();
        if (IntStream.range(0, lanes.size()).allMatch(i -> lanes.get(i) == this.paths.get(i).lane())) {
            return this;
        }
        return new LoadedLevel(this.cells, this.board,
                IntStream.range(0, lanes.size()).mapToObj(i -> this.paths.get(i).withLane(lanes.get(i))).toList(), this.catalog,
                this.ground, this.startingLives, this.spells);
    }

    public LoadedLevel withGround(BoardGround ground) {
        return new LoadedLevel(this.cells, this.board, this.paths, this.catalog, ground, this.startingLives, this.spells);
    }

    /** This level as one that starts with {@code lives}; the {@code EconomyLedger} holds what is left of them. */
    public LoadedLevel withStartingLives(int lives) {
        return new LoadedLevel(this.cells, this.board, this.paths, this.catalog, this.ground, lives, this.spells);
    }

    public LoadedLevel withBoard(BoardGeometry board) {
        return new LoadedLevel(this.cells, board, this.paths, this.catalog, this.ground, this.startingLives, this.spells);
    }

    public LoadedLevel withCatalog(EnemyCatalog catalog) {
        return new LoadedLevel(this.cells, this.board, this.paths, catalog, this.ground, this.startingLives, this.spells);
    }

    /** This level giving the player {@code spells} of its own. */
    public LoadedLevel withSpells(LevelSpellSet spells) {
        return new LoadedLevel(this.cells, this.board, this.paths, this.catalog, this.ground, this.startingLives, spells);
    }
}
