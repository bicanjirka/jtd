package td.balance;

import td.GameEngine;
import td.cell.CellGrid;
import td.damage.DamageCount;
import td.damage.DamageMix;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.enemy.StandRule;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.path.ArcLengthPath;
import td.path.Point;
import td.path.Vec2;
import td.util.RandomSource;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.wave.RoundPay;
import td.wave.RoundSummary;
import td.world.GameHost;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.DoubleFunction;

/**
 * Measures enemies against a {@link ProbeRig} instead of towers: a round walks a board with no tower on it while the
 * rig lands a loadout, and the measure is the weakest loadout that lets nothing through. It runs the real engine, so
 * heals, shields, spawns, hiding and dodging count for what they do, and how fast an enemy walks counts as the time
 * the rig has.
 */
final class PowerBench {

    /** How long the straight lane of a {@link #lane} is. */
    private static final int LANE_CELLS = 14;
    private static final int LANE_HEIGHT = 3;
    private static final int UNLIMITED_LIVES = 1_000_000;
    private static final int TICK_BUDGET = 40_000;
    private static final int SEEDS = 4;
    private static final long FIRST_SEED = 1L;
    /** Above this a loadout is taken to never get through: the enemy is immune to it. */
    private static final double MOST = 500_000;
    private static final double TOLERANCE = 0.01;
    /** A cell this near a lane is one a tower would be built on. */
    private static final double BESIDE_CELLS = 1.6;
    private static final String NOTHING = "e";

    private PowerBench() {
    }

    /**
     * A board that is one straight lane with one round, {@code script}, of {@code content}'s enemies: its own and
     * the built-in ones. An empty round follows it, so its kills pay as they would before a level's last round. None of
     * {@code content}'s own enemies stands on it, whatever its fight.
     */
    static LevelDefinition lane(LevelDefinition content, String script) {
        PathDefinition path = PathDefinition.of(List.of(new Point(-1, 1), new Point(LANE_CELLS, 1)));
        return sending(LevelDefinition.of("Power lane", LANE_CELLS, LANE_HEIGHT, List.of(path), List.of(RoundDefinition.of(NOTHING))),
                content, script);
    }

    /** {@code board} with one round, {@code script}, of {@code content}'s enemies, as {@link #lane} sends it. */
    static LevelDefinition sending(LevelDefinition board, LevelDefinition content, String script) {
        return board.withRounds(List.of(RoundDefinition.of(script), RoundDefinition.of(NOTHING)))
                .withCustomEnemies(content.customEnemies().stream().map(PowerBench::neverStanding).toList())
                .withCustomRankedEnemies(content.customRankedEnemies().stream()
                        .map(enemy -> enemy.cloneAs(enemy.definitionFor(Rank.BOSS).id(), PowerBench::neverStanding))
                        .toList())
                .withStartingCredits(0)
                .withStartingLives(UNLIMITED_LIVES);
    }

    /**
     * {@code enemy} without its stand and what answers one: the lane has no place of its level's to stand at, and one
     * that stood where a probe cannot hurt it would neither fall nor leak.
     */
    private static EnemyDefinition neverStanding(EnemyDefinition enemy) {
        EnemyDefinition walking = enemy.withMechanics(enemy.fight().mechanics().stream()
                .filter(mechanic -> enemy.fight().mechanic(StandRule.class).stream().noneMatch(mechanic::equals)).toList());
        return walking.withMechanics(walking.fight().mechanics().stream()
                .filter(mechanic -> mechanic.fits(walking)).toList());
    }

    /** {@code level} with only its round {@code round}, on every lane open in it. */
    static LevelDefinition oneRound(LevelDefinition level, int round) {
        return rebuilt(level, round, level.rounds().get(round).lanes());
    }

    /** {@code level} with only what its round {@code round} sends down lane {@code lane} of those open in it. */
    static LevelDefinition oneLane(LevelDefinition level, int round, int lane) {
        List<String> lanes = new ArrayList<>();
        for (int i = 0; i < level.rounds().get(round).lanes().size(); i++) {
            lanes.add(i == lane ? level.rounds().get(round).lane(i) : NOTHING);
        }
        return rebuilt(level, round, lanes);
    }

    /** A round that sends nothing down any lane {@code level} has open in its round {@code round}, counted from 1. */
    static RoundDefinition quiet(LevelDefinition level, int round) {
        return RoundDefinition.of(Collections.nCopies(level.lanesIn(round).size(), NOTHING).toArray(String[]::new));
    }

    /**
     * {@code lanes}, paying as they do as round {@code round} of {@code level}: an empty round follows them unless it
     * is the level's last, which pays nothing. What the round is set to pay is not in it ({@link #said}).
     */
    private static List<RoundDefinition> paidLike(LevelDefinition level, int round, List<String> lanes) {
        RoundDefinition alone = RoundDefinition.of(lanes.toArray(String[]::new));
        boolean last = round + 1 >= level.rounds().size();
        return last ? List.of(alone) : List.of(alone, quiet(level, round + 2));
    }

    /** What each round of {@code level} says it pays before it is played, in the order of the rounds. */
    static List<RoundPay> said(LevelDefinition level) {
        GameEngine engine = new GameEngine(GameHost.noOp());
        engine.loadLevel(level);
        return engine.waveProgress().rounds().stream().map(RoundSummary::pay).toList();
    }

    /** {@code level} from its round {@code round} on, so on that round's lanes, sending {@code lanes} in its place and nothing after. */
    private static LevelDefinition rebuilt(LevelDefinition level, int round, List<String> lanes) {
        return level.fromRound(round + 1).withRounds(paidLike(level, round, lanes)).withStartingCredits(0)
                .withStartingLives(UNLIMITED_LIVES);
    }

    /** Lets {@code level}'s first round walk through with nothing in its way. */
    static Passage passage(LevelDefinition level) {
        GameEngine engine = GameEngine.housePlayed(GameHost.noOp(), RandomSource.seeded(FIRST_SEED));
        engine.loadLevel(level);
        engine.requestNextWave();
        int tick = 1;
        int firstLeak = 0;
        int lastSpawn = 1;
        engine.doTick(tick);
        long waiting = waiting(engine);
        while (tick < TICK_BUDGET && !engine.isWaveReady() && !engine.outcome().isOver()) {
            tick++;
            engine.doTick(tick);
            if (firstLeak == 0 && engine.getGameWorld().enemies().leaks() > 0) {
                firstLeak = tick;
            }
            long still = waiting(engine);
            if (still < waiting) {
                lastSpawn = tick;
            }
            waiting = still;
        }
        return new Passage(firstLeak, firstLeak == 0 ? 0 : lastSpawn);
    }

    /**
     * The smallest {@code scale} at which {@code loadoutAt} lets nothing of {@code level}'s first round through,
     * averaged over the seeds; infinite when no loadout within reason does.
     *
     * @param start  a scale to try first
     * @param before the damage the level has seen before the round, which an enemy that adapts reads
     */
    static double threshold(LevelDefinition level, DoubleFunction<ProbeRig.Loadout> loadoutAt, double start,
                            DamageMix before) {
        double sum = 0;
        for (long seed = FIRST_SEED; seed < FIRST_SEED + SEEDS; seed++) {
            double low = 0;
            double high = start;
            while (run(level, loadoutAt.apply(high), before, seed).leaked()) {
                low = high;
                high *= 2;
                if (high > MOST * start) {
                    return Double.POSITIVE_INFINITY;
                }
            }
            while (high - low > TOLERANCE * high) {
                double middle = (low + high) / 2;
                if (run(level, loadoutAt.apply(middle), before, seed).leaked()) {
                    low = middle;
                } else {
                    high = middle;
                }
            }
            sum += high;
        }
        return sum / SEEDS;
    }

    /** Plays {@code level}'s first round under {@code loadout} until something leaks or nothing is left. */
    static Outcome run(LevelDefinition level, ProbeRig.Loadout loadout, DamageMix before, long seed) {
        GameEngine engine = GameEngine.housePlayed(GameHost.noOp(), RandomSource.seeded(seed));
        engine.loadLevel(level);
        engine.getGameWorld().damageTally().restore(DamageCount.of(before, DamageMix.none()));
        engine.getGameWorld().playtestHooks().add(new ProbeRig(engine.getGameWorld(), loadout, emplacements(engine)));
        engine.requestNextWave();
        int tick = 1;
        engine.doTick(tick);
        while (tick < TICK_BUDGET && !engine.isWaveReady() && !engine.outcome().isOver()
                && engine.getGameWorld().enemies().leaks() == 0) {
            tick++;
            engine.doTick(tick);
        }
        boolean leaked = engine.getGameWorld().enemies().leaks() > 0 || engine.outcome() == LevelOutcome.LOST;
        return new Outcome(leaked, tick, engine.getGameWorld().economy().getCredits());
    }

    private static long waiting(GameEngine engine) {
        return Arrays.stream(engine.getGameWorld().enemies().getEnemies()).filter(EnemyMob::isInactive).count();
    }

    /** The centres of the buildable cells beside a lane: where a defence would stand. */
    private static List<Vec2> emplacements(GameEngine engine) {
        int scale = engine.getGameWorld().getBoard().scale();
        List<ArcLengthPath> lanes = engine.getGameWorld().level().paths().stream()
                .flatMap(lane -> ArcLengthPath.of(lane.path()).stream()).toList();
        List<Vec2> cells = new ArrayList<>();
        CellGrid grid = engine.cells();
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                Vec2 centre = new Point(x, y).centre(scale);
                if (grid.at(x, y).buildable() && lanes.stream()
                        .anyMatch(lane -> lane.nearest(centre.x(), centre.y()).distance() <= BESIDE_CELLS * scale)) {
                    cells.add(centre);
                }
            }
        }
        return cells;
    }

    /**
     * How a round under a rig ended.
     *
     * @param leaked  whether an enemy got through
     * @param ticks   when the first enemy got through, or when the last one died
     * @param credits what the kills paid
     */
    record Outcome(boolean leaked, int ticks, int credits) {
    }

    /**
     * How a round walks a board nothing defends.
     *
     * @param walkTicks   when its first enemy got through; none when it sends nothing
     * @param streamTicks when the last of it walked in
     */
    record Passage(int walkTicks, int streamTicks) {

        boolean empty() {
            return this.walkTicks == 0;
        }
    }
}
