package td;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.fixtures.TowerFixtures;
import td.tower.Departure;
import td.tower.MomentMemory;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.TowerRoster;
import td.util.TickSpeed;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.atomic.AtomicInteger;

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
                        LoopDriverTest::noOp));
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
                        shown::incrementAndGet));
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
}
