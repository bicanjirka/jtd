package td;

import org.junit.jupiter.api.Test;
import td.util.TickSpeed;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class TransportControlTest {

    private final List<TickSpeed> paced = new ArrayList<>();
    private final AtomicBoolean waveReady = new AtomicBoolean();
    private final AtomicBoolean standingStill = new AtomicBoolean();
    private final AtomicBoolean resultsToCome = new AtomicBoolean();
    private final AtomicInteger wavesSent = new AtomicInteger();
    private final AtomicInteger playedOn = new AtomicInteger();
    private final AtomicInteger steps = new AtomicInteger();
    private final AtomicLong clock = new AtomicLong();
    private final TransportControl transport = new TransportControl(this.paced::add, this.steps::incrementAndGet,
            this.playedOn::incrementAndGet, this.waveReady::get, this.wavesSent::incrementAndGet, this.standingStill::get,
            this.resultsToCome::get, this.clock::get);

    @Test
    void pausingDuringAWavePausesAndSendsNothing() {
        this.transport.setSpeed(TickSpeed.FAST);

        this.transport.pausePressed();

        assertThat(this.transport.speed()).isEqualTo(TickSpeed.PAUSED);
        assertThat(this.paced).last().isEqualTo(TickSpeed.PAUSED);
        assertThat(this.wavesSent).hasValue(0);
    }

    @Test
    void pausingWhileABossHoldsTheGameStillSkipsThatInstead() {
        this.transport.setSpeed(TickSpeed.FAST);
        this.standingStill.set(true);

        this.transport.pausePressed();

        assertThat(this.transport.speed()).isEqualTo(TickSpeed.FAST);
    }

    @Test
    void pausingBetweenWavesPlaysOnAtTheLastSpeedAndSendsTheWave() {
        this.transport.setSpeed(TickSpeed.FAST);
        this.waveReady.set(true);

        this.transport.pausePressed();

        assertThat(this.transport.speed()).isEqualTo(TickSpeed.FAST);
        assertThat(this.wavesSent).hasValue(1);
    }

    @Test
    void aPressRightAfterTheOneThatSentAWaveNeitherPausesNorSendsAnotherUntilAMomentHasPassed() {
        this.waveReady.set(true);
        this.transport.pausePressed();
        this.transport.pausePressed();
        this.waveReady.set(false);

        this.transport.pausePressed();
        TickSpeed atOnce = this.transport.speed();
        this.clock.addAndGet(TransportControl.SENT_MILLIS);
        this.transport.pausePressed();

        assertThat(this.wavesSent).hasValue(1);
        assertThat(atOnce).isEqualTo(TickSpeed.NORMAL);
        assertThat(this.transport.speed()).isEqualTo(TickSpeed.PAUSED);
    }

    @Test
    void pausingWhilePausedResumesTheLastSpeedPlayed() {
        this.transport.setSpeed(TickSpeed.SUPER_FAST);
        this.transport.setSpeed(TickSpeed.PAUSED);

        this.transport.pausePressed();

        assertThat(this.transport.speed()).isEqualTo(TickSpeed.SUPER_FAST);
    }

    @Test
    void aSpeedChosenPlaysOnThroughWhatSlowsTheGameAndAPauseLiftedDoesNot() {
        this.transport.playAt(TickSpeed.FAST);
        int byTheSpeedChosen = this.playedOn.get();

        this.transport.pausePressed();
        this.transport.pausePressed();

        assertThat(byTheSpeedChosen).isEqualTo(1);
        assertThat(this.transport.speed()).isEqualTo(TickSpeed.FAST);
        assertThat(this.playedOn).hasValue(1);
    }

    @Test
    void playingSendsAWaveOnlyWhenOneWaits() {
        this.transport.playAt(TickSpeed.FAST);
        this.waveReady.set(true);
        this.transport.playAt(TickSpeed.NORMAL);

        assertThat(this.wavesSent).hasValue(1);
        assertThat(this.transport.speed()).isEqualTo(TickSpeed.NORMAL);
    }

    @Test
    void theEndingOfAWonLevelRunsAtNormalSpeedAndPlayResumesAtItsOwn() {
        this.transport.setSpeed(TickSpeed.SUPER_FAST);

        this.transport.runEnding();

        assertThat(this.paced).last().isEqualTo(TickSpeed.NORMAL);
        assertThat(this.transport.speed()).isEqualTo(TickSpeed.NORMAL);
        assertThat(this.transport.playSpeed()).isEqualTo(TickSpeed.SUPER_FAST);
    }

    @Test
    void pausingInALostGameThatPausedItselfSkipsToItsResultsAndPlaysOnOnlyOnceTheyHaveCome() {
        this.transport.setSpeed(TickSpeed.FAST);
        this.transport.setSpeed(TickSpeed.PAUSED);
        this.resultsToCome.set(true);

        this.transport.pausePressed();
        TickSpeed whileToCome = this.transport.speed();
        this.resultsToCome.set(false);
        this.transport.pausePressed();

        assertThat(whileToCome).isEqualTo(TickSpeed.PAUSED);
        assertThat(this.transport.speed()).isEqualTo(TickSpeed.FAST);
    }

    @Test
    void steppingPausesARunningGameAndRunsOneTick() {
        this.transport.setSpeed(TickSpeed.NORMAL);

        this.transport.stepOneTick();

        assertThat(this.transport.speed()).isEqualTo(TickSpeed.PAUSED);
        assertThat(this.steps).hasValue(1);
    }
}
