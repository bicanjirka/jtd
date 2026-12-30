package td;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import td.damage.Damage;
import td.enemy.EnemyMob;
import td.fixtures.FakeGameHost;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.ui.board.BoardRenderer;
import td.ui.enemy.EndingLengths;
import td.ui.enemy.TurnLengths;
import td.ui.render.RenderFrame;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** The results wait for what the board tells of a win, so a place or a boss's dark that never came to rest would keep them for good. */
class WonLevelResultsTest {

    private static final long A_TICK = (long) (1_000_000_000L / TickRate.TICKS_PER_SECOND);
    private static final int TOO_LONG = (int) (30 * TickRate.TICKS_PER_SECOND);

    static List<LevelDefinition> levels() {
        return new BuiltInLevelCatalog().levels();
    }

    @ParameterizedTest
    @MethodSource("levels")
    void theResultsOfEveryLevelWonComeByThemselvesAndOnlyOnceTheBoardIsAtRest(LevelDefinition level) {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(level);
        List<Boolean> restedAsTheyCame = new ArrayList<>();
        LoopDriver<RenderFrame> driver = driver(engine, restedAsTheyCame);
        engine.requestJumpToWave(engine.getWaveCount());
        driver.loop().advance(A_TICK);
        engine.nextWave();

        while (engine.outcome() == LevelOutcome.PLAYING) {
            for (EnemyMob enemy : engine.getGameWorld().enemies().getEnemies()) {
                enemy.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
            }
            driver.loop().advance(A_TICK);
        }
        for (int i = 0; i < TOO_LONG && restedAsTheyCame.isEmpty(); i++) {
            driver.loop().advance(A_TICK);
        }

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.WON);
        assertThat(restedAsTheyCame).containsExactly(true);
    }

    private static LoopDriver<RenderFrame> driver(GameEngine engine, List<Boolean> restedAsTheyCame) {
        BoardRenderer boards = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, Optional::empty, List::of,
                engine::getCurrentWaveIndex);
        List<LoopDriver<RenderFrame>> driver = new ArrayList<>();
        LoopDriver.EndReactions ended = new LoopDriver.EndReactions(_ -> noOp(),
                () -> restedAsTheyCame.add(driver.getFirst().frame().orElseThrow().isAtRest()));
        driver.add(new LoopDriver<>(engine, WonLevelResultsTest::noOp,
                new RenderPulse<>(engine, boards::buildFrame, RenderFrame::boardShow, TurnLengths::seconds), _ -> "", Runnable::run,
                new LoopDriver.Reactions(WonLevelResultsTest::noOp, WonLevelResultsTest::noOp, ended, WonLevelResultsTest::noOp),
                new ShowLengths<>(TurnLengths::seconds,
                        time -> EndingLengths.readTicks(List.of(engine.getGameWorld().enemies().getEnemies()), time), RenderFrame::isAtRest,
                        new ShowLengths.SlowMoments<>(_ -> false, _ -> false))));
        return driver.getFirst();
    }

    private static void noOp() {
    }
}
