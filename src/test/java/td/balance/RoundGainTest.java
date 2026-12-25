package td.balance;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** The gain over real rounds, on what two teams held as the test says it. */
class RoundGainTest {

    private static final double CLOSE = 1e-6;

    @Test
    void everyRoundCountsAlikeHoweverToughItsEnemiesGot() {
        List<List<Double>> before = List.of(List.of(100d, 100d), List.of(1_000d, 1_000d));
        List<List<Double>> held = List.of(List.of(400d, 400d), List.of(1_000d, 1_000d));

        RoundGain gain = RoundGain.of(held, before);

        assertThat(gain.percent()).isCloseTo(100, within(CLOSE));
        assertThat(gain.error()).isCloseTo(0, within(CLOSE));
        assertThat(gain.ofRounds().getFirst()).isCloseTo(300, within(CLOSE));
        assertThat(gain.ofRounds().getLast()).isCloseTo(0, within(CLOSE));
    }

    @Test
    void twiceAsMuchOnOneSeedAndHalfOnAnotherIsNoGainWithAnError() {
        RoundGain gain = RoundGain.of(List.of(List.of(200d, 50d)), List.of(List.of(100d, 100d)));

        assertThat(gain.percent()).isCloseTo(0, within(CLOSE));
        assertThat(gain.error()).isCloseTo(100 * Math.log(2), within(CLOSE));
    }
}
