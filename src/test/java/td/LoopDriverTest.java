package td;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.economy.EconomyDelta;
import td.economy.EconomyLedger;
import td.enemy.DefinedEnemyMob;
import td.enemy.Phases;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.fixtures.TowerFixtures;
import td.level.LevelOutcome;
import td.tower.Departure;
import td.tower.MomentMemory;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerRoster;
import td.util.TickSpeed;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/** The loop is driven with made-up time through {@code advance}, as {@code GameLoopTest} drives it. */
class LoopDriverTest {

    private static final long HALF_A_SECOND = 500_000_000L;

    private static void noOp() {
    }

    @Test
    void aTowerSoldWhilePausedIsStampedByTheNextFrameAndForgottenOnTheWallClockWithoutATick() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        TowerRoster roster = engine.getGameWorld().towers();
        Tower sold = TowerFixtures.tower(TowerFactory.Type.SNIPER, engine.getGameWorld(), 0, 0);
        roster.add(sold);
        LoopDriver<List<Departure>> driver = new LoopDriver<>(engine, LoopDriverTest::noOp,
                (_, _, _, _) -> roster.departed(), _ -> "", Runnable::run,
                new LoopDriver.Reactions(LoopDriverTest::noOp, LoopDriverTest::noOp, _ -> noOp(),
                        LoopDriverTest::noOp), _ -> 1);
        driver.loop().setSpeed(TickSpeed.PAUSED);
        driver.loop().advance(HALF_A_SECOND);
        roster.sell(sold);

        driver.loop().advance(HALF_A_SECOND);
        Optional<List<Departure>> sinking = driver.frame();
        driver.loop().advance((long) (MomentMemory.SECONDS * 1_000_000_000L));

        assertThat(driver.time()).isZero();
        assertThat(sinking).contains(List.of(new Departure(sold, OptionalDouble.of(1.0))));
        assertThat(roster.departed()).isEmpty();
    }

    @Test
    void aFramePublishedWhileTheLastStillWaitsForTheEdtIsNotQueuedBehindIt() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Deque<Runnable> waiting = new ArrayDeque<>();
        AtomicInteger shown = new AtomicInteger();
        LoopDriver<Integer> driver = new LoopDriver<>(engine, LoopDriverTest::noOp, (_, _, _, _) -> 0, _ -> "",
                waiting::add, new LoopDriver.Reactions(LoopDriverTest::noOp, LoopDriverTest::noOp, _ -> noOp(),
                        shown::incrementAndGet), _ -> 1);
        driver.loop().setSpeed(TickSpeed.PAUSED);

        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);
        int queuedBehindASlowEdt = waiting.size();
        waiting.remove().run();
        driver.loop().advance(HALF_A_SECOND);
        waiting.remove().run();

        assertThat(queuedBehindASlowEdt).isEqualTo(1);
        assertThat(shown).hasValue(2);
    }

    @Test
    void aBossStandstillHoldsTheTicksUntilItsTimeIsOverAndThenTheyRunAgain() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        LoopDriver<Integer> driver = standingStillForASecond(engine, _ -> noOp());
        DefinedEnemyMob boss = bossWithALastPhase(engine);
        driver.loop().advance(HALF_A_SECOND);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        driver.loop().advance(HALF_A_SECOND);
        int asItBegan = driver.time();

        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);
        int asItEnded = driver.time();
        driver.loop().advance(HALF_A_SECOND);

        assertThat(asItBegan).isEqualTo(2);
        assertThat(asItEnded).isEqualTo(2);
        assertThat(driver.time()).isEqualTo(3);
    }

    @Test
    void aLevelThatEndsInABossStandstillIsReportedOnceItIsOverAndOnlyOnce() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        List<LevelOutcome> reported = new ArrayList<>();
        LoopDriver<Integer> driver = standingStillForASecond(engine, reported::add);
        DefinedEnemyMob boss = bossWithALastPhase(engine);
        driver.loop().advance(HALF_A_SECOND);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        EconomyLedger economy = engine.getGameWorld().economy();
        economy.apply(EconomyDelta.lives(-economy.state().lives()));

        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);
        List<LevelOutcome> meanwhile = List.copyOf(reported);
        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
        assertThat(meanwhile).isEmpty();
        assertThat(reported).containsExactly(LevelOutcome.LOST);
    }

    private static LoopDriver<Integer> standingStillForASecond(GameEngine engine, Consumer<LevelOutcome> levelEnded) {
        return new LoopDriver<>(engine, LoopDriverTest::noOp, (_, _, _, _) -> 0, _ -> "", Runnable::run,
                new LoopDriver.Reactions(LoopDriverTest::noOp, LoopDriverTest::noOp, levelEnded, LoopDriverTest::noOp),
                _ -> 1);
    }

    private static DefinedEnemyMob bossWithALastPhase(GameEngine engine) {
        return EnemyFixtures.liveMob(engine.getGameWorld(), EnemyFixtures.simpleDefinition("boss")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())));
    }
}
