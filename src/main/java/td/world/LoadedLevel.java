package td.world;

import td.board.BoardGeometry;
import td.board.BoardGround;
import td.board.Landmark;
import td.cell.CellGrid;
import td.enemy.EnemyCatalog;
import td.enemy.Rank;
import td.path.Lane;
import td.path.Path;
import td.path.PathColor;
import td.spell.LevelSpellSet;
import td.spell.SpellGround;
import td.wave.Wave;

import java.util.Comparator;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Everything a level install replaces, as one immutable value published through
 * {@link GameWorld#level()}. The parts are correlated: the board describes the grid, and the roads of every act
 * marked its unbuildable cells.
 * <p>
 * {@link #paths()} are the lanes enemies walk now. They follow the round ({@link #inRound}), so whoever shows or
 * measures another round than the one in play asks {@link #lanesAt}, and whoever means all the ground the level's roads
 * cover asks {@link #roads()}.
 * <p>
 * {@link #wavesAt(int)} is everything round N starts, one wave for each lane open in it. {@link #none()} means no level
 * is loaded.
 *
 * @param waves what each round sends, round by round: a wave for each lane open in it, in the lanes' order
 */
public record LoadedLevel(CellGrid cells, BoardGeometry board, Acts acts, List<List<Wave>> waves, EnemyCatalog catalog,
                          BoardGround ground, int startingLives) implements SpellGround {

    /** Copies the rounds, so the caller cannot change them after publication. */
    public LoadedLevel {
        waves = waves.stream().map(List::copyOf).toList();
        for (int round = 0; round < waves.size(); round++) {
            int open = acts.after(round).inPlay().size();
            if (waves.get(round).size() != open) {
                throw new IllegalArgumentException("Round " + (round + 1) + " has waves for " + waves.get(round).size()
                        + " lanes, not " + open);
            }
        }
    }

    /**
     * One act of {@code paths}, every lane open, with no waves, on a plain ground, with no lives and no spells of its
     * own: {@link #withWaves}, {@link #withGround}, {@link #withStartingLives} and {@link #withSpells} say otherwise.
     */
    public LoadedLevel(CellGrid cells, BoardGeometry board, List<PathRuntime> paths, EnemyCatalog catalog) {
        this(cells, board, Acts.whole(paths), catalog);
    }

    /** As the level of one act, played in {@code acts}. */
    public LoadedLevel(CellGrid cells, BoardGeometry board, Acts acts, EnemyCatalog catalog) {
        this(cells, board, acts, List.of(), catalog, BoardGround.plain(), 0);
    }

    /** Fresh each call: a catalog takes registrations, so no two worlds may share one. */
    public static LoadedLevel none() {
        // One degenerate path rather than none, so laneAt(0) resolves before any level loads.
        return new LoadedLevel(CellGrid.empty(), BoardGeometry.empty(),
                List.of(new PathRuntime(new Path(List.of()), PathColor.DEFAULT)), EnemyCatalog.builtIn());
    }

    public boolean isLoaded() {
        return this.cells.isLoaded();
    }

    /** The lanes enemies walk now: the open ones of the act in play, as a fight left them. */
    public List<PathRuntime> paths() {
        return this.acts.inPlay();
    }

    @Override
    public List<Lane> lanes() {
        return this.paths().stream().map(PathRuntime::lane).toList();
    }

    @Override
    public List<Landmark> landmarks() {
        return this.ground.landmarks();
    }

    public int pathCount() {
        return this.paths().size();
    }

    public Lane laneAt(int pathIndex) {
        return this.paths().get(pathIndex).lane();
    }

    /** Whether {@code lane} is lane {@code pathIndex} of those in play, whatever a fight has done to either since. */
    public boolean plays(int pathIndex, Lane lane) {
        return pathIndex < this.pathCount() && this.laneAt(pathIndex).authored() == lane.authored();
    }

    /** Every lane of every act as authored: all the ground the level's roads cover, whichever of them are open. */
    public List<PathRuntime> roads() {
        return this.acts.roads();
    }

    /**
     * The lanes round {@code round}, counted from 0, is played on, in the order its waves take them: those in play where
     * they are its own, the rest as authored. Past the last round, those of the last.
     */
    public List<PathRuntime> lanesAt(int round) {
        return this.acts.after(this.lastRoundAtMost(round)).inPlay();
    }

    /**
     * This level with the lanes in play that {@code roundsPast} rounds past leave: those of the round that comes then,
     * and of the last round once every round is past. This one if they are in play already, so nothing is republished
     * for a round that changes no lane.
     */
    public LoadedLevel inRound(int roundsPast) {
        return this.withActs(this.acts.after(this.lastRoundAtMost(roundsPast)));
    }

    private int lastRoundAtMost(int round) {
        return Math.clamp(round, 0, Math.max(0, this.waveCount() - 1));
    }

    /** Rounds in this level; {@code 0} for {@link #none()}. */
    public int waveCount() {
        return this.waves.size();
    }

    /**
     * Every wave of round {@code round}, in the order of the lanes open in it.
     *
     * @throws IndexOutOfBoundsException for a missing round
     */
    public List<Wave> wavesAt(int round) {
        return this.waves.get(round);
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
        return new LoadedLevel(this.cells, this.board, Acts.whole(List.of(new PathRuntime(path, PathColor.DEFAULT))),
                List.of(), this.catalog, this.ground, this.startingLives);
    }

    /**
     * This level sending other waves down the same lanes, which stay as a fight left them.
     *
     * @param byRound each round's waves, one for each lane open in it
     */
    public LoadedLevel withWaves(List<List<Wave>> byRound) {
        return new LoadedLevel(this.cells, this.board, this.acts, byRound, this.catalog, this.ground, this.startingLives);
    }

    /** This level with lane {@code pathIndex} of those in play running as {@code lane} does; this one if it already does. */
    public LoadedLevel withLane(int pathIndex, Lane lane) {
        return this.withActs(this.acts.withLane(pathIndex, lane));
    }

    /** This level with every lane in play running as {@code change} makes it; this one if no lane changes, so nothing is republished for it. */
    public LoadedLevel withEveryLane(UnaryOperator<Lane> change) {
        return this.withActs(this.acts.withEveryLane(change));
    }

    private LoadedLevel withActs(Acts acts) {
        return acts == this.acts ? this
                : new LoadedLevel(this.cells, this.board, acts, this.waves, this.catalog, this.ground, this.startingLives);
    }

    public LoadedLevel withGround(BoardGround ground) {
        return new LoadedLevel(this.cells, this.board, this.acts, this.waves, this.catalog, ground, this.startingLives);
    }

    /** This level as one that starts with {@code lives}; the {@code EconomyLedger} holds what is left of them. */
    public LoadedLevel withStartingLives(int lives) {
        return new LoadedLevel(this.cells, this.board, this.acts, this.waves, this.catalog, this.ground, lives);
    }

    public LoadedLevel withBoard(BoardGeometry board) {
        return new LoadedLevel(this.cells, board, this.acts, this.waves, this.catalog, this.ground, this.startingLives);
    }

    public LoadedLevel withCatalog(EnemyCatalog catalog) {
        return new LoadedLevel(this.cells, this.board, this.acts, this.waves, catalog, this.ground, this.startingLives);
    }

    /** This level giving the player {@code spells} of its own in every act. */
    public LoadedLevel withSpells(LevelSpellSet spells) {
        return this.withActs(this.acts.withSpells(spells));
    }

    /** The spells the level gives the player in the act in play. */
    public LevelSpellSet spells() {
        return this.acts.act().spells();
    }
}
