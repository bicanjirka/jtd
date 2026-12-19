package td.balance;

import td.GameEngine;
import td.balance.BenchScenarios.Scenario;
import td.economy.EconomyDelta;
import td.enemy.RankedEnemy;
import td.level.LevelDefinition;
import td.path.Point;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.mortar.MortarTower;
import td.tower.upgrade.UpgradeTree;
import td.util.RandomSource;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.world.GameHost;

import java.util.List;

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
    private static final int SIDE_CELLS = 10;
    private static final int TURN = SIDE_CELLS - 2;
    private static final LevelDefinition BOARD = LevelDefinition.of("Bench lane", SIDE_CELLS, SIDE_CELLS,
            List.of(PathDefinition.of(List.of(new Point(-1, 1), new Point(TURN, 1), new Point(TURN, 4), new Point(1, 4),
                    new Point(1, 8), new Point(SIDE_CELLS, 8)))), List.of(RoundDefinition.of("e")));
    private static final int GRANTED_CREDITS = 10_000_000;
    private static final int TICK_BUDGET = 27_000;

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

    /** The lane sending {@code script}, of {@code mobs} and the built-in enemies. */
    static LevelDefinition sending(List<RankedEnemy> mobs, String script) {
        return PowerBench.sending(BOARD, EnemyMeter.NO_CONTENT.withCustomRankedEnemies(mobs), script);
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
