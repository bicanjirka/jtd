package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.cell.Cell;
import td.cell.CellGrid;
import td.cell.CellHighlight;
import td.economy.EconomyDelta;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.path.Lane;
import td.result.LevelResult;
import td.save.GameSave;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.util.GameStartupException;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.wave.RoundPay;
import td.wave.RoundSummary;
import td.wave.Wave;
import td.wave.WaveProgress;
import td.world.GameHost;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Queue;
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
    // Pair with the wave list only through waveProgress(). Written by stand() alone, which publishes the lanes with it.
    private volatile RoundState round = RoundState.before(0);
    private volatile boolean startWave = false;
    // Game loop: the time of the tick running, which a wave started in it starts its clock at.
    private int tickTime = 0;
    // Drawn as a level starts and taken from a save; each wave's luck comes from it and the wave's number.
    private volatile long gameSeed = 0L;
    // The game as the last wave was sent, published whole as it is sent.
    private volatile Optional<GameSave> checkpoint = Optional.empty();
    // Written once, on the tick that decides the level.
    private volatile Optional<LevelResult> result = Optional.empty();

    public GameEngine(GameHost host) {
        this(new GameWorld(host));
    }

    /** For a run that has to be reproducible. */
    public GameEngine(GameHost host, RandomSource random) {
        this(new GameWorld(host, random));
    }

    /**
     * A reproducible engine with no player at it, for the balance tools and the harness: every tower casts its player's
     * spell itself, at its own aim, as soon as it is ready.
     */
    public static GameEngine housePlayed(GameHost host, RandomSource random) {
        GameEngine engine = new GameEngine(host, random);
        engine.getGameWorld().playtestRules().setSpellsCastThemselves(true);
        return engine;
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

    /** How many rounds came before the one out, or before the one that waits while none is; any thread. */
    public int roundsBefore() {
        return this.round.roundsBefore();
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
                .mapToObj(round -> new RoundSummary(installed.highestRankAt(round), state.leaked().contains(round)).withPay(new RoundPay(installed.bountyAt(round),
                        installed.clearBonusAt(round), state.bonusesPaid().getOrDefault(round, 0))))
                .toList();
    }

    public boolean isWaveReady() {
        return this.round.isWaveReady();
    }

    public LevelOutcome outcome() {
        return this.round.outcome();
    }

    /** How the level ended, every figure as of the tick that decided it; empty until then. The outcome is told first. */
    public Optional<LevelResult> result() {
        return this.result;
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
     * to the menu and picking another level calls it again. A level that can't be loaded leaves the one in play as it is.
     *
     * @throws td.util.GameStartupException when the level can't be built, as {@link LevelBuilder#build} says
     */
    public void loadLevel(LevelDefinition level) {
        LoadedLevel built = LevelBuilder.build(level, this.gameWorld);
        unloadCurrentLevel();
        this.tickTime = 0;
        this.gameWorld.enemySelection().requestClear();

        this.levelName = level.name();
        this.gameSeed = this.gameWorld.newGameSeed();
        this.gameWorld.installLevel(built);

        this.gameWorld.economy().startEconomy(level.startingCredits(), level.startingLives());
        LOG.info("Level loaded: {} ({}x{} board, {} paths, {} waves per path, {} starting credits, {} starting lives)",
                level.name(), level.width(), level.height(), built.pathCount(),
                built.waveCount(),
                level.startingCredits(), level.startingLives());
    }

    /**
     * Has the level in play send {@code written}'s rounds from its next wave on: whole, or not at all. The board, the
     * towers, the money, the round reached and the checkpoint stay. Like {@link #restore}, it writes the level the game
     * loop reads, so no tick may run meanwhile. While a round is out, call it only to put a game back right after: a round
     * takes the bonus it pays from the level as its last enemy falls.
     *
     * @return why nothing changed; empty once the rounds are in play
     */
    public Optional<String> changeRounds(LevelDefinition written) {
        LoadedLevel installed = this.gameWorld.level();
        if (!installed.isLoaded() || !written.name().equals(this.levelName)) {
            return Optional.of("The rounds are of " + written.name() + ": load that level first");
        }
        if (written.roads().size() != installed.roads().size()) {
            return Optional.of("The level is written with " + written.roads().size() + " lanes now and played with "
                    + installed.roads().size() + ": restart the level");
        }
        if (written.rounds().size() != installed.waveCount()) {
            return Optional.of("The level is written with " + written.rounds().size() + " rounds now and played with "
                    + installed.waveCount() + ": restart the level");
        }
        OptionalInt moved = IntStream.range(0, installed.waveCount())
                .filter(round -> written.lanesIn(round + 1).size() != installed.lanesAt(round).size()).findFirst();
        if (moved.isPresent()) {
            return Optional.of("Round " + (moved.getAsInt() + 1) + " is written for other lanes now than it is played on: restart the level");
        }
        try {
            this.gameWorld.installLevel(installed.withWaves(LevelBuilder.waves(written, this.gameWorld, installed)));
        } catch (GameStartupException e) {
            // Typed content: reported to whoever wrote it, not fatal.
            return Optional.of(e.getMessage());
        }
        LOG.info("Rounds changed: {}", written.name());
        return Optional.empty();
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
        this.gameWorld.enemies().bossLog().clear();
        this.gameWorld.hitFeed().clear();
        this.gameWorld.phaseTurn().end();
        this.gameWorld.towerFreezes().clear();
        this.gameWorld.spells().clear();
        this.startWave = false;
        this.requests.clear();
        this.stand(RoundState.before(0));
        this.gameWorld.waves().reset();
        this.checkpoint = Optional.empty();
        this.result = Optional.empty();
    }

    /**
     * Only sets a flag that {@link #doTick} consumes, so spawning always happens on the game-loop
     * thread in tick order.
     */
    public void requestNextWave() {
        this.startWave = true;
    }

    /**
     * Sends the waiting wave between two ticks: the tick after this is its first, as it is for one {@link #doTick} sends.
     *
     * @return whether a wave actually started
     */
    public boolean nextWave() {
        return this.sendWave(this.tickTime + 1);
    }

    /** Sends the waiting wave, whose first tick is {@code firstTick}; whether there was one. */
    private boolean sendWave(int firstTick) {
        LoadedLevel installed = this.gameWorld.level();
        RoundState state = this.round;
        if (state.canBegin(installed.waveCount())) {
            // Saved once every tower is ready, so what a purchase since the last tick still owed it is in the save.
            this.clearBoard();
            this.checkpoint = this.save();
            // A fight that turned the lanes over and ended other than by its boss's fall, a round cleared by hand, left them so.
            this.gameWorld.changeEveryLane(Lane::forward);
            this.gameWorld.zones().startWave(firstTick);
            this.gameWorld.reseed(waveSeed(this.gameSeed, state.wave()));
            List<Wave> starting = installed.wavesAt(state.wave());
            List<EnemyMob> spawned = new ArrayList<>();
            int totalEnemies = 0;
            for (Wave w : starting) {
                spawned.addAll(List.of(w.spawn()));
                totalEnemies += w.enemyCount();
            }
            this.stand(state.begun(this.gameWorld.enemies().leaks()));
            this.gameWorld.spells().roundSent(state.wave());
            this.gameWorld.enemies().setEnemies(spawned.toArray(new EnemyMob[0]));
            this.gameWorld.startWave(starting, firstTick);
            LOG.info("Round {}/{} started, {} paths, {} enemies", state.wave() + 1, installed.waveCount(),
                    starting.size(), totalEnemies);
            return true;
        }
        return false;
    }

    /**
     * The round stands as {@code next} from now on, and the lanes in play are those of the rounds before it: the one place
     * the round is set, so a wave won, sent, skipped, jumped to, restarted or loaded cannot leave the two apart. On the
     * game loop, or while it is stopped. A level lost keeps the lanes it was lost on, where its enemies still walk.
     */
    private void stand(RoundState next) {
        if (next == this.round) {
            return;
        }
        if (next.phase() != RoundState.Phase.LOST) {
            this.gameWorld.changeRound(next.roundsBefore());
        }
        this.round = next;
    }

    /** The seed wave {@code round} (0-based) draws its luck from: the game's, and the wave's own number. */
    private static long waveSeed(long gameSeed, int round) {
        return gameSeed * 31L + round;
    }

    /**
     * One tick of the simulation. Once the level is over it runs on, so what was moving comes to its end, but changes no
     * result: the enemies act in full, the towers stand down, no wave starts, and the closed
     * {@link td.economy.EconomyLedger} counts nothing. The tick that decides the level still counts in full.
     *
     * @return whether this tick started a new wave
     */
    public boolean doTick(int time) {
        this.applyRequests();
        boolean over = this.outcome().isOver();
        LOG.debug("doTick t={}", time);
        this.tickTime = time;
        this.gameWorld.enemyObservation().beginTick(time);
        boolean waveStarted = false;
        if (this.startWave) {
            // Dropped once answered, sent or not: one pressed as the last wave went out would send the next by itself.
            waveStarted = this.sendWave(time);
            this.startWave = false;
        }
        this.gameWorld.disruptions().clear();
        for (EnemyMob enemy : this.gameWorld.enemies().getEnemies()) {
            enemy.doTick(time);
        }
        this.gameWorld.projectiles().doTick(time);
        this.gameWorld.zones().doTick(time);
        this.gameWorld.playtestHooks().doTick(time);
        this.gameWorld.towers().noteTick();
        List<Tower> towers = this.gameWorld.towers().all();
        this.gameWorld.daylight().clear();
        boolean emissionChanged = false;
        for (Tower tower : towers) {
            emissionChanged |= tower.beginTick(time) && tower.emitsBuffs();
        }
        if (emissionChanged) {
            this.gameWorld.towers().lightChanged();
        }
        // Every tower has begun its tick, so a cast sees it frozen or not as its turn will; the caster acts on it
        // in its turn below.
        boolean enemiesOut = this.round.phase() == RoundState.Phase.RUNNING
                || this.round.phase() == RoundState.Phase.OCCUPIED;
        this.gameWorld.spells().castDue(time, !over && enemiesOut, this.placement.highlight());
        for (Tower tower : towers) {
            if (over) {
                tower.standDown(time);
            } else {
                tower.doTick(time);
            }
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
        this.stand(bonus > 0 ? after.paidBonus(after.wave() - 1, bonus) : after);
        if (roundCleared) {
            this.gameWorld.zones().endWave();
            this.gameWorld.towers().endWave();
            this.gameWorld.waves().cleared(this.tickTime, after.wave());
            this.gameWorld.spells().roundWon();
            if (bonus > 0) {
                this.gameWorld.economy().apply(EconomyDelta.clearBonus(bonus));
                LOG.info("Round {} cleared with no leak, {} bonus credits", after.wave(), bonus);
            }
            if (after.isWaveReady()) {
                LOG.info("Wave {} cleared, ready for the next one", after.wave());
            }
        }
        this.closeIfOver(before);
    }

    /** What the round that just ended earned for clearing: its bonus, or nothing if an enemy escaped it. */
    private int clearBonusEarned(RoundState ended) {
        int round = ended.wave() - 1;
        LoadedLevel installed = this.gameWorld.level();
        if (ended.leaked().contains(round) || round >= installed.waveCount()) {
            return 0;
        }
        return installed.clearBonusAt(round);
    }

    /**
     * Reads the level's result and closes the books if it was decided since {@code before}. Whatever decides a level calls
     * this, once all that still counts is paid.
     */
    private void closeIfOver(RoundState before) {
        LevelOutcome reached = this.outcome();
        if (reached.isOver() && !before.outcome().isOver()) {
            this.result = Optional.of(LevelResults.of(this.gameWorld, this.round, this.tickTime));
            this.gameWorld.economy().close();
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
        this.gameWorld.enemySelection().applyRequest(this.gameWorld.enemies());
        this.stand(this.round.joinedBy(this.gameWorld.enemies().aliveCount()));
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

    /** Any thread: selects the enemy nearest this board pixel once the requests are applied. */
    public void requestEnemySelectionAt(int boardX, int boardY) {
        this.gameWorld.enemySelection().requestAt(boardX, boardY);
    }

    /** Any thread: drops the enemy selection once the requests are applied. */
    public void clearEnemySelection() {
        this.gameWorld.enemySelection().requestClear();
    }

    /**
     * Game-loop thread, once per frame build: snapshots the selected enemy.
     */
    public Optional<EnemyInspection> inspectSelectedEnemy() {
        return this.gameWorld.enemySelection().inspect(this.gameWorld.enemies());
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
        if (!this.isBetweenRounds()) {
            return Optional.empty();
        }
        return Optional.of(this.restorer.save(this.levelName, this.round, this.gameSeed));
    }

    /**
     * The game as the break stands, made as a wave's checkpoint is: every tower ready and the board clear, so what a
     * purchase since the last tick still owed it is in the save. It touches the towers, so no tick may run meanwhile.
     * Empty, and nothing touched, when {@link #save} would be.
     */
    public Optional<GameSave> breakSave() {
        if (this.isBetweenRounds()) {
            this.clearBoard();
        }
        return this.save();
    }

    /** Whether a round waits on a clear board, which is when a game can be saved. */
    private boolean isBetweenRounds() {
        return this.isWaveReady() && this.gameWorld.level().isLoaded();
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
        this.stand(RoundState.between(save.nextWave() - 1, save.history().leaked(), save.history().bonusesPaid()));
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
            this.stand(before.skipped(this.gameWorld.enemies().leaks()));
            if (!this.nextWave()) {
                this.stand(this.round.won());
                this.closeIfOver(before);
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
            this.stand(this.round.jumpedTo(next));
            this.checkpoint = Optional.empty();
        });
        return next;
    }

    /**
     * Leaves the board as a wave starts from: no shot in flight, no zone, no boss's standstill, nothing held by a spell
     * of the level's, no daylight of a tick that a loaded game never ran, and every tower thawed and ready. The towers' state is the game loop's, so this
     * runs on it, or while no loop runs.
     */
    private void clearBoard() {
        this.gameWorld.projectiles().clear();
        this.gameWorld.zones().clear();
        this.gameWorld.phaseTurn().end();
        this.gameWorld.spells().letGo();
        this.gameWorld.daylight().clear();
        this.gameWorld.towerFreezes().clear();
        this.gameWorld.towers().readyForWave();
        this.gameWorld.waves().ended(this.tickTime);
    }
}
