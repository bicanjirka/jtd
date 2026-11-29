package td.balance;

import td.GameEngine;
import td.balance.BenchScenarios.Scenario;
import td.economy.EconomyDelta;
import td.level.LevelDefinition;
import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.mortar.MortarTower;
import td.tower.upgrade.UpgradeTree;
import td.util.RandomSource;
import td.world.GameHost;

import java.util.List;

/**
 * The tower bench's straight test lane in the real engine: towers standing on it with credits to spare and every
 * gate waived, and whether they let nothing of a scenario's wave through.
 */
final class BenchLane {

    /** The cell the tower measured stands on. */
    static final Point SUBJECT = new Point(6, 0);
    /** The cell beside it, where the second tower of a pair stands. */
    static final Point SECOND = new Point(7, 0);
    /**
     * The cells a team stands on, both sides of the lane round the subject's: the first is the middle, within a
     * support's reach of every other.
     */
    static final List<Point> TEAM = List.of(SUBJECT, new Point(5, 0), SECOND, new Point(6, 2), new Point(5, 2),
            new Point(7, 2), new Point(4, 0));
    private static final int GRANTED_CREDITS = 10_000_000;
    private static final int TICK_BUDGET = 12_000;

    private BenchLane() {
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

    /** Whether {@code stands} let nothing of {@code scenario} through when each enemy has {@code health} points. */
    static boolean holds(Scenario scenario, List<Stand> stands, double health, long seed) {
        GameEngine engine = engine(scenario.lane(health), seed);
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
        engine.requestNextWave();
        int tick = 1;
        engine.doTick(tick);
        while (tick < TICK_BUDGET && !engine.isWaveReady() && !engine.outcome().isOver()
                && engine.getGameWorld().enemies().leaks() == 0) {
            tick++;
            engine.doTick(tick);
        }
        return tick < TICK_BUDGET && engine.getGameWorld().enemies().leaks() == 0;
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
        return engine(EnemyMeter.NO_CONTENT, CapacitySearch.FIRST_SEED);
    }

    private static GameEngine engine(LevelDefinition level, long seed) {
        GameEngine engine = new GameEngine(GameHost.noOp(), RandomSource.seeded(seed));
        engine.loadLevel(level);
        engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
        engine.getGameWorld().economy().apply(EconomyDelta.credits(GRANTED_CREDITS));
        return engine;
    }
}
