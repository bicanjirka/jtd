package td.balance;

import td.GameEngine;
import td.balance.BenchScenarios.Scenario;
import td.economy.EconomyDelta;
import td.enemy.EnemyMob;
import td.enemy.RankedEnemy;
import td.level.LevelDefinition;
import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.mortar.MortarTower;
import td.tower.upgrade.UpgradeTree;
import td.util.RandomSource;
import td.util.TickRate;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.world.GameHost;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntConsumer;
import java.util.stream.LongStream;

/**
 * The tower bench's test lane in the real engine: towers standing on it with credits to spare and every gate waived, and
 * whether they let nothing of a scenario's wave through. It winds, three passes of it three and four cells apart, so that
 * from the subject's cell a tower sees about as much path as on a good cell of a level's board whatever its range: on a
 * straight lane the further a tower reaches, the more it is cut short.
 */
final class BenchLane {

    /** The cell the tower measured stands on, between two passes and beside one of them. */
    static final Point SUBJECT = new Point(4, 3);
    /** The cell beside it, where the second tower of a pair stands. */
    static final Point SECOND = new Point(5, 3);
    /** The cell on its other side. */
    static final Point THIRD = new Point(3, 3);
    /**
     * The cells a team stands on, between the same two passes round the subject's: the first is the middle, within a
     * support's reach of every other.
     */
    static final List<Point> TEAM = List.of(SUBJECT, THIRD, SECOND, new Point(4, 2), new Point(3, 2), new Point(5, 2),
            new Point(2, 3));
    /** The cells the second tower of each kind stands on when a team has two, in the order of {@link #TEAM}. */
    static final List<Point> TWINS = List.of(new Point(1, 2), new Point(2, 2), new Point(6, 3), new Point(6, 2), new Point(1, 3),
            new Point(7, 2), new Point(7, 3));
    private static final int SIDE_CELLS = 10;
    private static final int TURN = SIDE_CELLS - 2;
    private static final LevelDefinition BOARD = LevelDefinition.of("Bench lane", SIDE_CELLS, SIDE_CELLS,
            List.of(PathDefinition.of(List.of(new Point(-1, 1), new Point(TURN, 1), new Point(TURN, 4), new Point(1, 4),
                    new Point(1, 8), new Point(SIDE_CELLS, 8)))), List.of(RoundDefinition.of("e")));
    private static final int GRANTED_CREDITS = 10_000_000;
    private static final int TICK_BUDGET = 27_000;
    private static final int DUEL_SEEDS = 5;

    private BenchLane() {
    }

    /** Whether the house caster casts each tower's player's spell in a fight, at the tower's own aim as soon as it is ready. */
    enum HouseCaster {
        /** Nobody casts: that aim is too far from a player's to weigh a tower by. */
        OFF,
        ON
    }

    /**
     * A tower on a cell owning {@code owned}, bought in that order, with {@code xp}: what opens the tiers whose free
     * bonuses it holds.
     */
    record Stand(TowerFactory.Type type, Point cell, List<String> owned, int xp) {

        /** A tower with no XP, holding no tier's bonus. */
        Stand(TowerFactory.Type type, Point cell, List<String> owned) {
            this(type, cell, owned, 0);
        }
    }

    /** The lane sending {@code script}, of {@code mobs} and the built-in enemies. */
    static LevelDefinition sending(List<RankedEnemy> mobs, String script) {
        return PowerBench.sending(BOARD, EnemyMeter.NO_CONTENT.withCustomRankedEnemies(mobs), script);
    }

    /** Whether {@code stands} let nothing of {@code scenario} through when each enemy has {@code health} points. */
    static boolean holds(Scenario scenario, List<Stand> stands, double health, long seed, HouseCaster caster) {
        GameEngine engine = defended(scenario.lane(health), stands, seed, caster);
        int ticks = run(engine, _ -> {
        });
        return ticks < TICK_BUDGET && !leaked(engine);
    }

    /** How {@code stands} do against the wave of {@code lane}, whose first enemy is the one the fight is about. */
    static Duel duel(LevelDefinition lane, List<Stand> stands, HouseCaster caster) {
        return Duel.mean(LongStream.range(CapacitySearch.FIRST_SEED, CapacitySearch.FIRST_SEED + DUEL_SEEDS)
                .mapToObj(seed -> duel(lane, stands, seed, caster)).toList());
    }

    private static Duel duel(LevelDefinition lane, List<Stand> stands, long seed, HouseCaster caster) {
        GameEngine engine = defended(lane, stands, seed, caster);
        AtomicReference<EnemyMob> subject = new AtomicReference<>();
        AtomicInteger born = new AtomicInteger();
        AtomicInteger unhurt = new AtomicInteger();
        int ticks = run(engine, tick -> {
            EnemyMob[] there = engine.getGameWorld().enemies().getEnemies();
            if (subject.get() == null && there.length > 0) {
                subject.set(there[0]);
                born.set(there[0].getHealth());
            }
            if (subject.get() == null || subject.get().getHealth() == born.get() && unhurt.get() == tick - 1) {
                unhurt.set(tick);
            }
        });
        boolean died = ticks < TICK_BUDGET && !leaked(engine);
        double left = died || born.get() == 0 ? 0 : Math.clamp(subject.get().getHealth() / (double) born.get(), 0, 1);
        return new Duel(died, Math.max(1, ticks - unhurt.get()) / (double) TickRate.TICKS_PER_SECOND, left);
    }

    /**
     * How a defence did against one enemy of a health it has, not one searched.
     *
     * @param died    whether it and all it called died on the lane
     * @param seconds from the first hurt it takes until that, or until something got through
     * @param left    the share of its health it got through with; nothing when it died
     */
    record Duel(boolean died, double seconds, double left) {

        private static final double LEAST_LOSS = 0.1;

        /** {@code duels} on as many seeds as one: it died if it did on most of them. */
        static Duel mean(List<Duel> duels) {
            return new Duel(duels.stream().filter(Duel::died).count() * 2 > duels.size(),
                    duels.stream().mapToDouble(Duel::seconds).average().orElseThrow(),
                    duels.stream().mapToDouble(Duel::left).average().orElseThrow());
        }

        /**
         * How many times as fast as in {@code other} the enemy lost health. One that gets through is judged by what it lost,
         * not by how long that took, since a defence that holds it under fire for longer is no slower; one that dies, by how
         * soon as well.
         */
        double timesAsFastAs(Duel other) {
            double lost = this.lost() / other.lost();
            double sooner = other.seconds / this.seconds;
            if (this.left > 0) {
                return other.left > 0 ? lost : lost * Math.min(1, sooner);
            }
            return other.left > 0 ? lost * Math.max(1, sooner) : sooner;
        }

        /** Near a standstill with its own healing any damage would read as many times as fast. */
        private double lost() {
            return Math.max(LEAST_LOSS, 1 - this.left);
        }
    }

    /** {@code lane} with {@code stands} on it from before its first tick. */
    private static GameEngine defended(LevelDefinition lane, List<Stand> stands, long seed, HouseCaster caster) {
        GameEngine engine = engine(lane, seed);
        engine.getGameWorld().playtestRules().setSpellsCastThemselves(caster == HouseCaster.ON);
        for (Stand stand : stands) {
            Tower tower = Turn.place(engine, stand.type(), stand.cell()).orElseThrow();
            for (String id : stand.owned()) {
                if (!tower.upgradeTree().node(id).filter(tower::buyUpgrade).isPresent()) {
                    throw new IllegalStateException(stand.type() + " cannot buy " + id + " of " + stand.owned());
                }
            }
            tower.earnXp(stand.xp());
            MortarTower.drawMagazineAfresh(tower);
        }
        return engine;
    }

    /** Runs the first wave of {@code engine} until it is over, something gets through or the time is up; the ticks it took. */
    private static int run(GameEngine engine, IntConsumer afterEachTick) {
        engine.requestNextWave();
        int tick = 0;
        do {
            tick++;
            engine.doTick(tick);
            afterEachTick.accept(tick);
        } while (tick < TICK_BUDGET && !engine.isWaveReady() && !engine.outcome().isOver() && !leaked(engine));
        return tick;
    }

    private static boolean leaked(GameEngine engine) {
        return engine.getGameWorld().enemies().leaks() > 0;
    }

    /** The class a tower of {@code type} is an instance of, which names the source its prices are written in. */
    static Class<?> classOf(TowerFactory.Type type) {
        return Turn.place(idleEngine(), type, SUBJECT).orElseThrow().getClass();
    }

    /** The tree a tower of {@code type} is built with. */
    static UpgradeTree treeOf(TowerFactory.Type type) {
        return Turn.place(idleEngine(), type, SUBJECT).orElseThrow().upgradeTree();
    }

    /** The lane with no wave to send, for a tower that is only bought. */
    static GameEngine idleEngine() {
        return engine(BOARD, CapacitySearch.FIRST_SEED);
    }

    private static GameEngine engine(LevelDefinition level, long seed) {
        GameEngine engine = new GameEngine(GameHost.noOp(), RandomSource.seeded(seed));
        engine.loadLevel(level);
        engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
        engine.getGameWorld().economy().apply(EconomyDelta.credits(GRANTED_CREDITS));
        return engine;
    }
}
