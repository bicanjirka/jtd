package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.board.BoardGeometry;
import td.cell.Cell;
import td.cell.CellGrid;
import td.cell.CellHighlight;
import td.economy.EconomyDelta;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.path.Path;
import td.path.PathBuilder;
import td.path.PathCoverage;
import td.path.Point;
import td.save.GameSave;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.util.GameStartupException;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.wave.PathDefinition;
import td.wave.RoundPay;
import td.wave.RoundSummary;
import td.wave.Wave;
import td.wave.WaveContent;
import td.wave.WaveDefinition;
import td.wave.WaveProgress;
import td.wave.WaveScript;
import td.world.GameHost;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.IntStream;

/**
 * Game state and input semantics, with nothing Swing-specific: it can be built and driven entirely
 * from a test.
 * <p>
 * {@link #mouseClicked} and {@link #highlightCell} take board-relative pixels (0,0 is the board's
 * top-left), not screen coordinates.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class GameEngine {

    private static final Logger LOG = LoggerFactory.getLogger(GameEngine.class);

    private final GameWorld gameWorld;
    private final TowerPlacement placement;
    private final GameRestorer restorer;

    // Debug round commands from the EDT, applied on the game-loop thread.
    private final Queue<Runnable> requests = new ConcurrentLinkedQueue<>();

    private volatile String levelName = "";
    // Pair with the wave list only through waveProgress().
    private volatile RoundState round = RoundState.before(0);
    private volatile boolean startWave = false;
    // Game loop: the time of the tick running, which a wave started in it starts its clock at.
    private int tickTime = 0;
    // Drawn as a level starts and taken from a save; each wave's luck comes from it and the wave's number.
    private volatile long gameSeed = 0L;
    // The game as the last wave was sent, published whole as it is sent.
    private volatile Optional<GameSave> checkpoint = Optional.empty();

    public GameEngine(GameHost host) {
        this(new GameWorld(host));
    }

    /** For a run that has to be reproducible. */
    public GameEngine(GameHost host, RandomSource random) {
        this(new GameWorld(host, random));
    }

    private GameEngine(GameWorld gameWorld) {
        this.gameWorld = gameWorld;
        this.placement = new TowerPlacement(this.gameWorld, this.gameWorld::cells);
        this.restorer = new GameRestorer(this.gameWorld, this.placement);
    }

    public GameWorld getGameWorld() {
        return this.gameWorld;
    }

    public List<Tower> getTowers() {
        return this.gameWorld.towers().all();
    }

    /** Never null: before a level loads this is {@link CellGrid#empty()}. */
    public CellGrid cells() {
        return this.gameWorld.cells();
    }

    public int getCurrentWaveIndex() {
        return this.round.wave();
    }

    public int getWaveCount() {
        return this.gameWorld.level().waveCount();
    }

    /**
     * Wave index, count and neighbouring waves from one snapshot of the installed level. Use this
     * rather than combining {@link #getCurrentWaveIndex()} with {@link #getWaveCount()}: a level
     * installing between those two reads mixes two levels.
     */
    public WaveProgress waveProgress() {
        LoadedLevel installed = this.gameWorld.level();
        RoundState state = this.round;
        int index = state.wave();
        int count = installed.waveCount();
        if (index > count) {
            // The wave counter can outrun a freshly installed, shorter level.
            return new WaveProgress(count, roundsOf(installed, state), List.of(), List.of());
        }
        List<Wave> current = index > 0 ? installed.wavesAt(index - 1) : List.of();
        List<Wave> next = index < count ? installed.wavesAt(index) : List.of();
        return new WaveProgress(index, roundsOf(installed, state), current, next);
    }

    private static List<RoundSummary> roundsOf(LoadedLevel installed, RoundState state) {
        return IntStream.range(0, installed.waveCount())
                .mapToObj(round -> new RoundSummary(installed.highestRankAt(round), installed.uniqueAt(round),
                        state.leaked().contains(round)).withPay(new RoundPay(installed.bountyAt(round),
                        installed.clearBonusAt(round), state.bonusesPaid().getOrDefault(round, 0))))
                .toList();
    }

    public boolean isWaveReady() {
        return this.round.isWaveReady();
    }

    public LevelOutcome outcome() {
        return this.round.outcome();
    }

    /** The round as one value, for a reader that needs more than one part of it to agree. */
    RoundState round() {
        return this.round;
    }

    public boolean isPlacingTower() {
        return this.placement.isPlacing();
    }

    /**
     * Turns a level into live engine state. Idempotent: safe from any prior state, since returning
     * to the menu and picking another level calls it again.
     */
    public void loadLevel(LevelDefinition level) {
        unloadCurrentLevel();
        this.gameWorld.enemySelection().requestClear();
        int width = level.width();
        int height = level.height();
        int scale = this.gameWorld.getBoard().scale();
        CellGrid grid = CellGrid.of(width, height, scale);
        EnemyCatalog catalog = EnemyCatalog.builtIn();
        level.customEnemies().forEach(catalog::register);
        level.customRankedEnemies().forEach(catalog::register);

        List<PathRuntime> pathRuntimes = new ArrayList<>();
        List<PathDefinition> pathDefinitions = level.paths();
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
                pathWaves.add(new Wave(this.gameWorld, content, scatterSeed).withPath(pathIndex, speedMultiplier)
                        .withClearBonus(wd.clearBonus()));
            }
            pathRuntimes.add(new PathRuntime(path, pathWaves, pathDefinition.color()));
        }
        markUnbuildableCells(grid, pathRuntimes, scale);

        this.levelName = level.name();
        this.gameSeed = this.gameWorld.newGameSeed();
        this.gameWorld.installLevel(new LoadedLevel(grid,
                BoardGeometry.of(scale, width, height), pathRuntimes, catalog, level.ground()));

        this.gameWorld.economy().startEconomy(level.startingCredits(), level.startingLives());
        LOG.info("Level loaded: {} ({}x{} board, {} paths, {} waves per path, {} starting credits, {} starting lives)",
                level.name(), width, height, pathRuntimes.size(),
                pathRuntimes.isEmpty() ? 0 : pathRuntimes.getFirst().waves().size(),
                level.startingCredits(), level.startingLives());
    }

    /**
     * Discards everything the outgoing level owned. Must run before the new board is installed:
     * clearing towers maps their positions back to cells through the current board.
     */
    private void unloadCurrentLevel() {
        this.gameWorld.enemyObservation().endAll("level-ended");
        this.placement.reset();
        this.gameWorld.projectiles().clear();
        this.gameWorld.zones().clear();
        this.gameWorld.towers().clear();
        this.gameWorld.enemies().clear();
        this.gameWorld.damageTally().clear();
        this.startWave = false;
        this.requests.clear();
        this.round = RoundState.before(0);
        this.gameWorld.waves().reset();
        this.checkpoint = Optional.empty();
    }

    /**
     * Marks unbuildable every cell any path's real geometry covers, not just its authored corners.
     */
    private void markUnbuildableCells(CellGrid grid, List<PathRuntime> pathRuntimes, int scale) {
        Set<Point> unbuildable = new HashSet<>();
        for (PathRuntime pathRuntime : pathRuntimes) {
            unbuildable.addAll(PathCoverage.unbuildableCells(pathRuntime.path().points(), scale, grid.width(), grid.height()));
        }
        for (Point cell : unbuildable) {
            grid.at(cell.x(), cell.y()).setBuildable(false);
        }
    }

    /**
     * Only sets a flag that {@link #doTick} consumes, so spawning always happens on the game-loop
     * thread in tick order.
     */
    public void requestNextWave() {
        this.startWave = true;
    }

    /**
     * @return whether a wave actually started
     */
    public boolean nextWave() {
        LoadedLevel installed = this.gameWorld.level();
        RoundState state = this.round;
        if (state.canBegin(installed.waveCount())) {
            this.startWave = false;
            this.checkpoint = this.save();
            this.clearBoard();
            this.gameWorld.zones().startWave(this.tickTime);
            this.gameWorld.reseed(waveSeed(this.gameSeed, state.wave()));
            List<Wave> starting = installed.wavesAt(state.wave());
            List<EnemyMob> spawned = new ArrayList<>();
            int totalEnemies = 0;
            for (Wave w : starting) {
                spawned.addAll(List.of(w.spawn()));
                totalEnemies += w.enemyCount();
            }
            this.round = state.begun(this.gameWorld.enemies().leaks());
            this.gameWorld.enemies().setEnemies(spawned.toArray(new EnemyMob[0]));
            this.gameWorld.startWave(starting, this.tickTime);
            LOG.info("Round {}/{} started, {} paths, {} enemies", state.wave() + 1, installed.waveCount(),
                    starting.size(), totalEnemies);
            return true;
        }
        return false;
    }

    /** The seed wave {@code round} (0-based) draws its luck from: the game's, and the wave's own number. */
    private static long waveSeed(long gameSeed, int round) {
        return gameSeed * 31L + round;
    }

    /**
     * A no-op once the level is over, so nothing can change the outcome.
     *
     * @return whether this tick started a new wave
     */
    public boolean doTick(int time) {
        this.applyRequests();
        if (this.outcome().isOver()) {
            return false;
        }
        LOG.debug("doTick t={}", time);
        this.tickTime = time;
        this.gameWorld.enemyObservation().beginTick(time);
        boolean waveStarted = false;
        if (this.startWave) {
            waveStarted = this.nextWave();
        }
        this.gameWorld.disruptions().clear();
        for (EnemyMob enemy : this.gameWorld.enemies().getEnemies()) {
            enemy.doTick(time);
        }
        this.gameWorld.projectiles().doTick(time);
        this.gameWorld.zones().doTick(time);
        this.gameWorld.playtestHooks().doTick(time);
        List<Tower> towers = this.gameWorld.towers().all();
        this.gameWorld.daylight().clear();
        boolean emissionChanged = false;
        for (Tower tower : towers) {
            emissionChanged |= tower.beginTick(time) && tower.emitsBuffs();
        }
        if (emissionChanged) {
            towers.forEach(Tower::recalculateStats);
        }
        for (Tower tower : towers) {
            tower.doTick(time);
        }
        this.settleDeaths(time);
        this.gameWorld.enemyObservation().sweep(this.gameWorld.enemies());
        this.settleWave();
        return waveStarted;
    }

    /**
     * Lets every mob killed this tick run its on-death abilities now. A mob only notices its death
     * on its own next tick, which would land after {@link #settleWave} had already counted the
     * board as empty.
     */
    private void settleDeaths(int time) {
        for (EnemyMob enemy : this.gameWorld.enemies().getEnemies()) {
            if (enemy.isDead()) {
                enemy.doTick(time);
            }
        }
    }

    /**
     * Checked after the whole tick rather than on each death, so a death that spawns replacements
     * later in the same tick does not read as a cleared wave. Loss is checked first: a last enemy
     * leaking the last life loses.
     */
    private void settleWave() {
        RoundState before = this.round;
        RoundState after = before.settled(this.gameWorld.enemies().aliveCount(), this.gameWorld.enemies().leaks(),
                this.gameWorld.economy().state().isGameOver(), this.gameWorld.level().waveCount());
        boolean roundCleared = before.phase() == RoundState.Phase.RUNNING && after.phase() != RoundState.Phase.RUNNING
                && after.phase() != RoundState.Phase.LOST;
        int bonus = roundCleared ? this.clearBonusEarned(after) : 0;
        // Published with the round's end: whoever the end or the payment wakes reads what the round paid.
        this.round = bonus > 0 ? after.paidBonus(after.wave() - 1, bonus) : after;
        if (roundCleared) {
            this.gameWorld.zones().endWave();
            this.gameWorld.towers().all().forEach(Tower::endWave);
            this.gameWorld.waves().ended();
            if (bonus > 0) {
                this.gameWorld.economy().apply(EconomyDelta.clearBonus(bonus));
                LOG.info("Round {} cleared with no leak, {} bonus credits", after.wave(), bonus);
            }
            if (after.isWaveReady()) {
                LOG.info("Wave {} cleared, ready for the next one", after.wave());
            }
        }
        this.logIfOver(before);
    }

    /** What the round that just ended earned for clearing: its bonus, or nothing if an enemy escaped it. */
    private int clearBonusEarned(RoundState ended) {
        int round = ended.wave() - 1;
        LoadedLevel installed = this.gameWorld.level();
        if (ended.leaked().contains(round) || round >= installed.waveCount()) {
            return 0;
        }
        return Math.round(installed.clearBonusAt(round) * this.gameWorld.playtestRules().clearBonusScale());
    }

    private void logIfOver(RoundState before) {
        LevelOutcome reached = this.outcome();
        if (reached.isOver() && !before.outcome().isOver()) {
            LOG.info("Level over - {}, score={}", reached, this.gameWorld.economy().getScore());
        }
    }

    /**
     * Game-loop thread: applies the debug round commands asked for since the last call, and notes
     * enemies the dev panel put on a board waiting for its next wave. Runs while paused, when no
     * tick does.
     */
    void applyRequests() {
        for (Runnable request = this.requests.poll(); request != null; request = this.requests.poll()) {
            request.run();
        }
        this.round = this.round.joinedBy(this.gameWorld.enemies().aliveCount());
    }

    public void startPlacing(TowerFactory.Type t, float r) {
        if (!this.outcome().isOver()) {
            this.placement.start(t, r);
        }
    }

    public void cancelPlacing() {
        this.placement.cancel();
    }

    public void unSelectTower() {
        this.placement.unSelectTower();
    }

    /**
     * Frees a sold tower's cell. Reached through {@link GameHost#clearCell}, which keeps the tower
     * roster ignorant of the grid.
     */
    public void clearCell(int x, int y) {
        Cell cell = this.gameWorld.cells().at(x, y);
        cell.unSetTower();
        cell.setBuildable(true);
        this.placement.cellCleared(x, y);
    }

    public void highlightCell(int boardX, int boardY) {
        this.placement.highlightCell(boardX, boardY);
    }

    /** Any thread: the placement hover or selection outline, for the frame build. */
    public CellHighlight cellHighlight() {
        return this.placement.highlight();
    }

    /** Any thread: selects the enemy nearest this board pixel on the next frame build. */
    public void requestEnemySelectionAt(int boardX, int boardY) {
        this.gameWorld.enemySelection().requestAt(boardX, boardY);
    }

    /** Any thread: drops the enemy selection on the next frame build. */
    public void clearEnemySelection() {
        this.gameWorld.enemySelection().requestClear();
    }

    /**
     * Game-loop thread, once per frame build: applies pending selection requests and snapshots the
     * selected enemy.
     */
    public Optional<EnemyInspection> inspectSelectedEnemy() {
        return this.gameWorld.enemySelection().resolve(this.gameWorld.enemies());
    }

    /**
     * After the level is over a click can still select a tower to inspect, but never builds one.
     *
     * @return the tower selected by the click, or empty
     */
    public Optional<Tower> mouseClicked(int boardX, int boardY) {
        if (this.outcome().isOver()) {
            this.placement.cancel();
        }
        return this.placement.mouseClicked(boardX, boardY);
    }

    /**
     * The game as it stands between rounds, to load later: empty while a round runs or once the level is over. Any
     * thread; on the game loop as a wave is sent.
     */
    public Optional<GameSave> save() {
        if (!this.isWaveReady() || !this.gameWorld.level().isLoaded()) {
            return Optional.empty();
        }
        return Optional.of(this.restorer.save(this.levelName, this.round, this.gameSeed));
    }

    /**
     * The game as the last wave was sent, its purchases in the break before it included: what restarting the wave puts
     * back. Empty before the first wave of a level, and after a load or a jump until the next wave is sent.
     */
    public Optional<GameSave> checkpoint() {
        return this.checkpoint;
    }

    /**
     * Puts the last wave sent back as it was sent: everything bought since goes and its money comes back, and the wave
     * replays the same luck. Like {@link #restore}, it tears the board down, so no tick may run meanwhile.
     *
     * @return why it could not, or what of it is missing; empty once all of it is back
     */
    public Optional<String> restartWave() {
        Optional<GameSave> sent = this.checkpoint;
        return sent.map(save -> {
            Optional<String> problem = this.restore(save);
            this.checkpoint = sent;
            return problem;
        }).orElseGet(() -> Optional.of("No wave has been sent yet"));
    }

    /**
     * Puts {@code save}'s game on the board in place of the one running: its towers, its economy, the rounds played,
     * its luck, and its wave next. The towers are rebuilt in the order they were built, own their upgrades whatever
     * the gates, and record what the save says they were bought for. What can't be rebuilt any more, since the level
     * or a tower changed after the save, is left out and named: a game that loads only in part must not pass for the
     * saved one.
     *
     * @return why it could not load, or what of it is missing; empty once all of it loaded
     */
    public Optional<String> restore(GameSave save) {
        LoadedLevel installed = this.gameWorld.level();
        if (!installed.isLoaded() || !save.level().equals(this.levelName)) {
            return Optional.of("The save is of " + save.level() + ": load that level first");
        }
        if (save.nextWave() > installed.waveCount()) {
            return Optional.of("The level has no wave " + save.nextWave());
        }
        this.unloadCurrentLevel();
        this.round = RoundState.between(save.nextWave() - 1, save.history().leaked(), save.history().bonusesPaid());
        this.gameSeed = save.seed();
        List<RestoreProblem> missing = this.restorer.restore(save);
        this.clearBoard();
        LOG.info("Game loaded: {} before wave {}, {} towers", save.level(), save.nextWave(), save.towers().size());
        if (missing.isEmpty()) {
            return Optional.empty();
        }
        String problem = "Loaded before wave " + save.nextWave() + ", but " + missing.size() + " not rebuilt: "
                + String.join("; ", missing.stream().map(RestoreProblem::text).toList());
        LOG.warn(problem);
        return Optional.of(problem);
    }

    /**
     * Debug: on the next tick, or the next frame while paused, clears the current wave with no bounty
     * or score and starts the next; skipping the last wave wins.
     */
    public void requestSkipWave() {
        this.requests.add(() -> {
            if (this.outcome().isOver() || !this.gameWorld.level().isLoaded()) {
                return;
            }
            RoundState before = this.round;
            this.gameWorld.enemies().clear();
            this.clearBoard();
            this.round = before.skipped(this.gameWorld.enemies().leaks());
            if (!this.nextWave()) {
                this.round = this.round.won();
                this.logIfOver(before);
            }
        });
    }

    /**
     * Debug: on the next tick, or the next frame while paused, clears the board with no bounty or
     * score and makes wave {@code number} (1-based, clamped to the level) the next to start.
     *
     * @return the wave that will be next, or 0 if nothing is loaded or the level is over
     */
    public int requestJumpToWave(int number) {
        if (this.outcome().isOver() || !this.gameWorld.level().isLoaded()) {
            return 0;
        }
        int next = Math.max(1, Math.min(number, this.gameWorld.level().waveCount()));
        this.requests.add(() -> {
            if (this.outcome().isOver()) {
                return;
            }
            this.gameWorld.enemies().clear();
            this.clearBoard();
            this.startWave = false;
            this.round = this.round.jumpedTo(next);
            this.checkpoint = Optional.empty();
        });
        return next;
    }

    /**
     * Leaves the board as a wave starts from: no shot in flight, no zone, and every tower ready. The towers'
     * state is the game loop's, so this runs on it, or while no loop runs.
     */
    private void clearBoard() {
        this.gameWorld.projectiles().clear();
        this.gameWorld.zones().clear();
        this.gameWorld.towers().all().forEach(Tower::readyForWave);
        this.gameWorld.waves().ended();
    }

    /** Debug: grants credits through the normal economy path. */
    public void debugGrantCredits(int amount) {
        this.gameWorld.economy().apply(EconomyDelta.credits(amount));
    }
}
