package td.ui.control;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class SliderTrackTest {

    @ParameterizedTest
    @CsvSource({"14, 100, 0, 100", "14, 101, 0, 100", "3, 257, 0, 100", "0, 40, -20, 20", "5, 60, 7, 8"})
    void everyValueIsPickedAgainWhereItsKnobStandsOnATrackWithAPixelForEach(int from, int length, int least, int most) {
        SliderTrack track = new SliderTrack(from, length, least, most);

        assertThat(IntStream.rangeClosed(least, most)).allSatisfy(value ->
                assertThat(track.valueAt(track.pixelOf(value))).isEqualTo(value));
    }

    @ParameterizedTest
    @CsvSource({"14, 100, 0, 100", "3, 257, 0, 100", "9, 30, 0, 100", "0, 40, -20, 20"})
    void everyPixelGivesTheValueNearestToIt(int from, int length, int least, int most) {
        SliderTrack track = new SliderTrack(from, length, least, most);
        double pixelsPerValue = (double) length / (most - least);

        assertThat(IntStream.rangeClosed(from, from + length)).allSatisfy(x ->
                assertThat(Math.abs(from + (track.valueAt(x) - least) * pixelsPerValue - x))
                        .isLessThanOrEqualTo(pixelsPerValue / 2 + 1e-9));
    }

    @ParameterizedTest
    @CsvSource({"14, 100, 0, 100", "9, 30, 0, 100", "0, 40, -20, 20"})
    void theEndsHoldBeyondTheTrackAndBeyondTheRange(int from, int length, int least, int most) {
        SliderTrack track = new SliderTrack(from, length, least, most);

        assertThat(new int[]{track.valueAt(from), track.valueAt(from - 1), track.valueAt(-1000)}).containsOnly(least);
        assertThat(new int[]{track.valueAt(from + length), track.valueAt(from + length + 1), track.valueAt(9000)}).containsOnly(most);
        assertThat(new int[]{track.pixelOf(least), track.pixelOf(least - 1)}).containsOnly(from);
        assertThat(new int[]{track.pixelOf(most), track.pixelOf(most + 1)}).containsOnly(from + length);
    }

    @ParameterizedTest
    @CsvSource({"0, 0, 100", "-28, 0, 100", "100, 7, 7"})
    void aTrackWithNoRoomOrASingleValueStaysWithinItsRange(int length, int least, int most) {
        SliderTrack track = new SliderTrack(14, length, least, most);

        assertThat(IntStream.of(-50, 14, 40, 500).map(track::valueAt)).allMatch(value -> value >= least && value <= most);
        assertThat(track.pixelOf(least)).isEqualTo(14);
    }
}
