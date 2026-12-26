package td.sound.mix;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class MusicClockTest {

    private static final int BAR = 100;
    private static final long TURN = 340;

    @ParameterizedTest
    @ValueSource(longs = {0, 20, 1_000})
    void timeTurnedBackLeavesTheMusicBehindByTwiceAsLong(long at) {
        MusicClock turned = MusicClock.from(0).turnedBack(at, TURN);

        assertThat(turned.placeAt(at)).isEqualTo(at);
        assertThat(turned.placeAt(at + 1)).isEqualTo(at - 1);
        assertThat(turned.isBackwardAt(at + TURN - 1)).isTrue();
        assertThat(turned.isBackwardAt(at + TURN)).isFalse();
        assertThat(turned.placeAt(at + TURN)).isEqualTo(at - TURN);
        assertThat(turned.placeAt(at + TURN + 7)).isEqualTo(at - TURN + 7);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 49, 50, 51, 99, 1_240, 1_289, 1_290})
    void aTurnThatLeadsOnEndsOnABarLineAndJumpsHalfABarAtMostForIt(long at) {
        MusicClock turned = MusicClock.from(0).turnedBackToBar(at, TURN, BAR);

        assertThat(Math.floorMod(turned.placeAt(at + TURN), BAR)).isZero();
        assertThat(turned.placeAt(at) - at).isBetween(-BAR / 2L, BAR / 2L);
        assertThat(turned.placeAt(at + 1)).isEqualTo(turned.placeAt(at) - 1);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, 200, TURN - 1})
    void aTurnCutShortGoesForwardFromWhereItIsOrFromTheBarLineItWasComingTo(long into) {
        long at = 1_234;
        long cut = at + into;
        MusicClock turned = MusicClock.from(0).turnedBackToBar(at, TURN, BAR);

        MusicClock released = turned.released(cut);
        MusicClock arrived = turned.arrived(cut);

        assertThat(released.isBackwardAt(cut)).isFalse();
        assertThat(released.placeAt(cut)).isEqualTo(turned.placeAt(cut));
        assertThat(released.placeAt(cut + 1)).isEqualTo(turned.placeAt(cut) + 1);
        assertThat(arrived.isBackwardAt(cut)).isFalse();
        assertThat(arrived.placeAt(cut)).isEqualTo(turned.placeAt(at + TURN));
    }
}
