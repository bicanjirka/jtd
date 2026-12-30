package td;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.BoardShow;
import td.damage.Damage;
import td.economy.EconomyDelta;
import td.economy.EconomyLedger;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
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
import td.util.TickRate;
import td.util.TickSpeed;
import td.wave.RoundDefinition;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The loop is driven with made-up time through {@code advance}, as {@code GameLoopTest} drives it. */
class LoopDriverTest {

    private static final long HALF_A_SECOND = 500_000_000L;
    private static final ShowLengths.SlowMoments<Integer> NEVER_SLOW = new ShowLengths.SlowMoments<>(_ -> false, _ -> false);
    private static final ShowLengths<Integer> LENGTHS = new ShowLengths<>(_ -> 1, _ -> 0, _ -> true, NEVER_SLOW);
    private static final LoopDriver.EndReactions UNTOLD = new LoopDriver.EndReactions(_ -> noOp(), LoopDriverTest::noOp);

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
                new RenderPulse<>(engine, (_, _, _, _) -> roster.departed(), _ -> BoardShow.calm(), _ -> 1), _ -> "", Runnable::run,
                new LoopDriver.Reactions(LoopDriverTest::noOp, LoopDriverTest::noOp, UNTOLD,
                        LoopDriverTest::noOp), new ShowLengths<>(_ -> 1, _ -> 0, _ -> true, new ShowLengths.SlowMoments<>(_ -> false, _ -> false)));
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
        LoopDriver<Integer> driver = new LoopDriver<>(engine, LoopDriverTest::noOp,
                new RenderPulse<>(engine, (_, _, _, _) -> 0, _ -> BoardShow.calm(), _ -> 1), _ -> "", waiting::add, new LoopDriver.Reactions(LoopDriverTest::noOp, LoopDriverTest::noOp, UNTOLD,
                        shown::incrementAndGet), LENGTHS);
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
        LoopDriver<Integer> driver = standingStillForASecond(engine);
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
    void aFastGameRunsAtNormalSpeedForAMomentTheNextOneTooThoughThePlayerPlayedOnThroughTheFirst() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        AtomicBoolean shows = new AtomicBoolean(true);
        LoopDriver<Integer> driver = driver(engine, Runnable::run, UNTOLD, new ShowLengths<>(_ -> 1, _ -> 0, _ -> true,
                new ShowLengths.SlowMoments<>(_ -> shows.get(), _ -> false)));
        driver.loop().setSpeed(new TickSpeed(10));
        driver.loop().advance(TickRate.TICK_NANOS);

        int slowed = ticksInTenthsOfATick(driver);
        driver.playOn();
        driver.loop().advance(TickRate.TICK_NANOS);
        int playedOn = ticksInTenthsOfATick(driver);
        shows.set(false);
        int after = ticksInTenthsOfATick(driver);
        shows.set(true);
        driver.loop().advance(TickRate.TICK_NANOS);
        int slowedAgain = ticksInTenthsOfATick(driver);

        assertThat(slowed).isEqualTo(1);
        assertThat(playedOn).isEqualTo(10);
        assertThat(after).isEqualTo(10);
        assertThat(slowedAgain).isEqualTo(1);
    }

    /** The ticks that ten turns of the loop, a tenth of a tick at normal speed each, run. */
    private static int ticksInTenthsOfATick(LoopDriver<?> driver) {
        int before = driver.time();
        for (int turn = 0; turn < 10; turn++) {
            driver.loop().advance(TickRate.TICK_NANOS / 10);
        }
        return driver.time() - before;
    }

    @Test
    void aLevelThatEndsInABossStandstillIsToldDecidedAtOnceAndItsResultsOnceThatIsOverEachOnlyOnce() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        List<String> told = new ArrayList<>();
        LoopDriver<Integer> driver = endingTo(engine, Runnable::run, told,
                new ShowLengths<>(_ -> 1, _ -> 100, _ -> false, NEVER_SLOW));
        DefinedEnemyMob boss = bossWithALastPhase(engine);
        driver.loop().advance(HALF_A_SECOND);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        loseEveryLife(engine);

        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);
        List<String> meanwhile = List.copyOf(told);
        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);

        assertThat(meanwhile).containsExactly("LOST");
        assertThat(told).containsExactly("LOST", "results");
    }

    @Test
    void noTickFollowsTheDecidingOneUntilTheEdtHasTakenTheEndAndThenTheyRunOn() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Deque<Runnable> waiting = new ArrayDeque<>();
        LoopDriver<Integer> driver = endingTo(engine, waiting::add, new ArrayList<>(), LENGTHS);
        driver.loop().setSpeed(TickSpeed.SUPER_FAST);
        loseEveryLife(engine);

        advanceWithAStepAsked(driver);
        advanceWithAStepAsked(driver);
        int untaken = driver.time();
        runAll(waiting);
        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);

        assertThat(untaken).isEqualTo(1);
        assertThat(driver.time()).isEqualTo(2);
    }

    @Test
    void noTickFollowsAnEndDecidedBetweenTicksUntilTheEdtHasTakenIt() {
        GameEngine engine = engineInItsLastWave();
        Deque<Runnable> waiting = new ArrayDeque<>();
        LoopDriver<Integer> driver = endingTo(engine, waiting::add, new ArrayList<>(), LENGTHS);
        driver.loop().setSpeed(TickSpeed.PAUSED);
        engine.requestSkipWave();
        driver.loop().advance(HALF_A_SECOND);
        driver.loop().setSpeed(TickSpeed.SUPER_FAST);

        advanceWithAStepAsked(driver);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.WON);
        assertThat(driver.time()).isZero();
    }

    @Test
    void anEndTheEdtFailsToShowStillLetsTheTicksRunOn() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Deque<Runnable> waiting = new ArrayDeque<>();
        IllegalStateException failure = new IllegalStateException("failed on purpose");
        LoopDriver<Integer> driver = driver(engine, waiting::add, new LoopDriver.EndReactions(_ -> {
            throw failure;
        }, LoopDriverTest::noOp), LENGTHS);
        loseEveryLife(engine);
        driver.loop().advance(HALF_A_SECOND);

        assertThatThrownBy(() -> runAll(waiting)).isSameAs(failure);
        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);

        assertThat(driver.time()).isEqualTo(2);
    }

    @Test
    void anEndStillOnItsWayToTheEdtReachesNoGamePutInPlaySinceAndHoldsNoneOfItsTicks() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Deque<Runnable> waiting = new ArrayDeque<>();
        List<String> told = new ArrayList<>();
        LoopDriver<Integer> driver = endingTo(engine, waiting::add, told, LENGTHS);
        loseEveryLife(engine);
        driver.loop().advance(HALF_A_SECOND);
        int decidedAt = driver.time();

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        driver.forgetEnd();
        runAll(waiting);
        driver.loop().advance(HALF_A_SECOND);
        driver.loop().advance(HALF_A_SECOND);
        runAll(waiting);

        assertThat(told).isEmpty();
        assertThat(driver.time()).isEqualTo(decidedAt + 1);
    }

    @Test
    void aWonLevelsResultsWaitUntilItsLastDeathHasReadAndThenForTheBoardToRest() {
        GameEngine engine = engineInItsLastWave();
        AtomicBoolean atRest = new AtomicBoolean(true);
        List<String> told = new ArrayList<>();
        LoopDriver<Integer> driver = endingTo(engine, Runnable::run, told,
                new ShowLengths<>(_ -> 1, _ -> 2, _ -> atRest.get(), NEVER_SLOW));
        engine.getGameWorld().enemies().clear();
        driver.loop().advance(HALF_A_SECOND);

        driver.loop().advance(HALF_A_SECOND);
        List<String> beforeItHasRead = List.copyOf(told);
        atRest.set(false);
        driver.loop().advance(HALF_A_SECOND);
        List<String> beforeTheLightRests = List.copyOf(told);
        atRest.set(true);
        driver.loop().advance(HALF_A_SECOND);

        assertThat(beforeItHasRead).containsExactly("WON");
        assertThat(beforeTheLightRests).containsExactly("WON");
        assertThat(told).containsExactly("WON", "results");
    }

    @Test
    void askingForTheResultsEndsTheStandstillAndTheWaitTogether() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("fighter")), 100)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("fighter")
                        .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())
                                .pausingAtEnd()))));
        engine.nextWave();
        List<String> told = new ArrayList<>();
        LoopDriver<Integer> driver = endingTo(engine, Runnable::run, told, new ShowLengths<>(_ -> 100, _ -> 100, _ -> false, NEVER_SLOW));
        driver.loop().advance(HALF_A_SECOND);
        EnemyMob boss = engine.getGameWorld().enemies().getEnemies()[0];
        boss.doDamage(Damage.physical(2 * boss.getHealth()));
        driver.loop().advance(HALF_A_SECOND);
        boolean stoodStill = engine.getGameWorld().phaseTurn().isOn();

        boolean skipped = driver.skipToResults();
        driver.loop().advance(HALF_A_SECOND);

        assertThat(stoodStill).isTrue();
        assertThat(skipped).isTrue();
        assertThat(engine.getGameWorld().phaseTurn().isOn()).isFalse();
        assertThat(told).containsExactly("WON", "results");
        assertThat(driver.skipToResults()).isFalse();
    }

    private static GameEngine engineInItsLastWave() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("plain")), 100)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("plain"))));
        engine.nextWave();
        return engine;
    }

    private static void loseEveryLife(GameEngine engine) {
        EconomyLedger economy = engine.getGameWorld().economy();
        economy.apply(EconomyDelta.lives(-economy.state().lives()));
    }

    private static void advanceWithAStepAsked(LoopDriver<?> driver) {
        driver.loop().requestStep();
        driver.loop().advance(HALF_A_SECOND);
    }

    /** The EDT's turn: runs all that waits for it. */
    private static void runAll(Deque<Runnable> waiting) {
        while (!waiting.isEmpty()) {
            waiting.remove().run();
        }
    }

    private static LoopDriver<Integer> standingStillForASecond(GameEngine engine) {
        return driver(engine, Runnable::run, UNTOLD, LENGTHS);
    }

    /** A driver whose level's end is written down in {@code told}: the outcome, then the results. */
    private static LoopDriver<Integer> endingTo(GameEngine engine, Executor eventDispatch, List<String> told,
            ShowLengths<Integer> lengths) {
        return driver(engine, eventDispatch, new LoopDriver.EndReactions(outcome -> told.add(outcome.name()),
                () -> told.add("results")), lengths);
    }

    private static LoopDriver<Integer> driver(GameEngine engine, Executor eventDispatch, LoopDriver.EndReactions ended,
            ShowLengths<Integer> lengths) {
        return new LoopDriver<>(engine, LoopDriverTest::noOp,
                new RenderPulse<>(engine, (_, _, _, _) -> 0, _ -> BoardShow.calm(), _ -> 1), _ -> "", eventDispatch,
                new LoopDriver.Reactions(LoopDriverTest::noOp, LoopDriverTest::noOp, ended, LoopDriverTest::noOp), lengths);
    }

    private static DefinedEnemyMob bossWithALastPhase(GameEngine engine) {
        return EnemyFixtures.liveMob(engine.getGameWorld(), EnemyFixtures.simpleDefinition("boss")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())));
    }
}
