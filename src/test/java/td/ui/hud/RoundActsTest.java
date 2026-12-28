package td.ui.hud;

import org.junit.jupiter.api.Test;
import td.GameEngine;
import td.fixtures.FakeGameHost;
import td.fixtures.LevelFixtures;
import td.level.LevelDefinition;
import td.path.Path;
import td.wave.Wave;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class RoundActsTest {

    private static final LevelDefinition LEVEL = LevelFixtures.twoActLevelSending("e");
    private static final int ROUNDS = LevelFixtures.ROADS_OF_ACT_ROUNDS.size();

    private static WavesReadout told(GameEngine engine) {
        return WavesReadout.of(engine.waveProgress(), engine.isWaveReady(), engine.outcome(), RoundActs.of(LEVEL));
    }

    /** The roads of {@code level} that {@code round} has a row for, by their number among all. */
    private static List<Integer> roadsOf(WavesReadout.Round round, LoadedLevel level) {
        List<Path> roads = level.roads().stream().map(road -> road.lane().authored()).toList();
        return round.waves().stream().map(Wave::getPathIndex)
                .map(lane -> roads.indexOf(level.lanesAt(round.index()).get(lane).lane().authored())).toList();
    }

    @Test
    void theRoundToPrepareForIsToldWithItsActAndTheLanesOpenInItAndNoOther() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LEVEL);
        List<String> acts = new ArrayList<>();
        List<String> played = new ArrayList<>();
        List<List<Integer>> roads = new ArrayList<>();

        for (int round = 0; round < ROUNDS; round++) {
            WavesReadout.Round shown = told(engine).shown().orElseThrow();
            LoadedLevel level = engine.getGameWorld().level();
            acts.add(RoundActs.of(LEVEL).nameAt(shown.index()).orElseThrow());
            played.add(level.acts().act().name());
            roads.add(roadsOf(shown, level));
            engine.requestSkipWave();
            engine.doTick(round + 1);
        }

        assertThat(roads).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS);
        assertThat(acts).isEqualTo(played);
    }

    @Test
    void everyRoundStandsOnceUnderTheActItIsPlayedIn() {
        List<RoundActs.Span> spans = RoundActs.of(LEVEL).spans(ROUNDS);

        assertThat(spans.stream().flatMapToInt(act -> IntStream.range(act.first(), act.end()))).containsExactly(0, 1, 2, 3, 4, 5);
        assertThat(spans).allSatisfy(act -> assertThat(IntStream.range(act.first(), act.end()))
                .allMatch(round -> RoundActs.of(LEVEL).nameAt(round).equals(Optional.of(act.name()))));
    }
}
