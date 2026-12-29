package td.ui.hud;

import org.junit.jupiter.api.Test;
import td.enemy.Rank;
import td.fixtures.WorldFixtures;
import td.level.LevelOutcome;
import td.ui.hud.RoundStrip.State;
import td.wave.RoundPay;
import td.wave.RoundSummary;
import td.wave.Wave;
import td.wave.WaveContent;
import td.wave.WaveProgress;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WavesReadoutTest {

    private static final int ROUNDS = 4;
    private static final RoundSummary GRUNTS = new RoundSummary(Rank.GRUNT, false);

    private final List<Wave> current = List.of(wave());
    private final List<Wave> next = List.of(wave(), wave());

    private static Wave wave() {
        return new Wave(WorldFixtures.newWorld(), new WaveContent(List.of()), 1L);
    }

    /** As the engine reports it: the round in play's waves once one has started, the next one's while any is left. */
    private WaveProgress progress(int index, List<RoundSummary> rounds) {
        return new WaveProgress(index, rounds, index == 0 ? List.of() : this.current,
                index < rounds.size() ? this.next : List.of());
    }

    private WavesReadout readout(int index, boolean waveReady, LevelOutcome outcome) {
        return WavesReadout.of(this.progress(index, Collections.nCopies(ROUNDS, GRUNTS)), waveReady, outcome, RoundActs.one());
    }

    @Test
    void theRoundShownIsTheNextOneWhetherOrNotOneIsInPlay() {
        for (boolean waveReady : List.of(true, false)) {
            WavesReadout readout = this.readout(2, waveReady, LevelOutcome.PLAYING);

            assertThat(readout.shown().orElseThrow().number()).isEqualTo(3);
            assertThat(readout.shown().orElseThrow().waves()).isEqualTo(this.next);
        }
    }

    @Test
    void theLastRoundIsShownOnceItIsSent() {
        WavesReadout readout = this.readout(ROUNDS, false, LevelOutcome.PLAYING);

        assertThat(readout.shown().orElseThrow().number()).isEqualTo(ROUNDS);
        assertThat(readout.shown().orElseThrow().waves()).isEqualTo(this.current);
    }

    @Test
    void theRoundInPlayIsKnownWithTheEnemiesItHasLeftOnlyWhileItIsPlayed() {
        WavesReadout playing = this.readout(2, false, LevelOutcome.PLAYING);

        assertThat(playing.playing().orElseThrow().number()).isEqualTo(2);
        assertThat(playing.playing().orElseThrow().waves()).isEqualTo(this.current);
        assertThat(playing.left(7)).contains("2", "7");
        assertThat(this.readout(2, true, LevelOutcome.PLAYING).left(7)).isEmpty();
        assertThat(this.readout(2, false, LevelOutcome.LOST).left(7)).isEmpty();
    }

    @Test
    void onlyTheRoundInPlayAndTheNextOneCanBeLookedAt() {
        WavesReadout playing = this.readout(2, false, LevelOutcome.PLAYING);

        assertThat(playing.at(0)).isEmpty();
        assertThat(playing.at(1).orElseThrow().waves()).isEqualTo(this.current);
        assertThat(playing.at(2).orElseThrow().waves()).isEqualTo(this.next);
        assertThat(playing.at(3)).isEmpty();
    }

    @Test
    void aRoundCanBeSentOnlyBetweenRoundsWhileOneIsLeftAndTheLevelIsPlayed() {
        assertThat(this.readout(0, true, LevelOutcome.PLAYING).sendable()).isTrue();
        assertThat(this.readout(1, false, LevelOutcome.PLAYING).sendable()).isFalse();
        assertThat(this.readout(1, true, LevelOutcome.LOST).sendable()).isFalse();
        assertThat(this.readout(ROUNDS, true, LevelOutcome.WON).sendable()).isFalse();
    }

    @Test
    void aRoundMarksItsBountyAndTheClearBonusItOffers() {
        List<RoundSummary> rounds = new ArrayList<>(Collections.nCopies(ROUNDS, GRUNTS));
        rounds.set(0, GRUNTS.withPay(new RoundPay(86, 7, 0)));

        WavesReadout.Round next = WavesReadout.of(this.progress(0, rounds), true, LevelOutcome.PLAYING, RoundActs.one()).shown().orElseThrow();

        assertThat(next.pay()).isEqualTo("86+7");
        assertThat(next.payLines()).hasSize(2);
    }

    @Test
    void aClearedRoundMarksTheBonusItPaidAndALeakedOneOnlyItsBounty() {
        assertThat(RoundPayText.mark(new RoundPay(86, 7, 7), State.CLEARED)).isEqualTo("86+7");
        assertThat(RoundPayText.mark(new RoundPay(86, 7, 0), State.LEAKED)).isEqualTo("86");
    }

    @Test
    void aRoundThatPaysNothingHasNoMark() {
        assertThat(RoundPayText.mark(RoundPay.none(), State.AHEAD)).isEmpty();
    }

    @Test
    void withNoLevelThereIsNoRound() {
        WavesReadout readout = WavesReadout.of(WaveProgress.none(), true, LevelOutcome.PLAYING, RoundActs.one());

        assertThat(readout.shown()).isEmpty();
        assertThat(readout.sendable()).isFalse();
    }
}
