package td.wave;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WaveClockTest {

    @Test
    void aWaveStartingCountsItselfAndKeepsTheTickItStartedOnUntilItEnds() {
        WaveClock clock = WaveClock.first().start(120);

        WaveClock ended = clock.end(300);

        assertThat(clock.started()).isEqualTo(1);
        assertThat(clock.out()).isTrue();
        assertThat(ended.out()).isFalse();
        assertThat(ended.startTick()).isEqualTo(120);
    }

    @Test
    void theWaveClockKeepsTheTickItsWaveEndedOn() {
        WaveAnnouncer waves = new WaveAnnouncer();
        waves.announce(120);
        boolean answeredWhileOut = waves.ticksSinceWaveEnded(200).isPresent();

        waves.ended(300);
        waves.ended(350);

        assertThat(answeredWhileOut).isFalse();
        assertThat(waves.clock().endTick()).isEqualTo(300);
        assertThat(waves.ticksSinceWaveEnded(340)).hasValue(40);
    }

    @Test
    void startingOverKeepsTheCountSoAPurchaseStampedBeforeNeverMatchesAgain() {
        WaveClock clock = WaveClock.first().start(40).end(60).start(90);

        assertThat(clock.startOver()).isEqualTo(new WaveClock(2, false, 0, 0, 0));
    }
}
