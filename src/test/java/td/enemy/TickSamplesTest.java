package td.enemy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TickSamplesTest {

    private static final int STEP = TickSamples.EVERY_TICKS;
    private static final int KEPT = RewindAction.LONGEST_TICKS / STEP + 1;

    private final TickSamples samples = new TickSamples();

    @Test
    void itAnswersTheSampleNearestTheTicksAsked() {
        this.write(3);

        assertThat(this.samples.ago(0)).isEqualTo(3);
        assertThat(this.samples.ago(STEP - 1)).isEqualTo(2);
        assertThat(this.samples.ago(STEP + 1)).isEqualTo(2);
        assertThat(this.samples.ago(2 * STEP)).isEqualTo(1);
    }

    @Test
    void whatIsFurtherBackThanTheFirstSampleIsNotReached() {
        this.write(2);

        assertThat(this.samples.reaches(STEP)).isTrue();
        assertThat(this.samples.reaches(2 * STEP)).isFalse();
        assertThat(this.samples.ago(2 * STEP)).isEqualTo(1);
    }

    @Test
    void aValueFromLongerAgoThanItKeepsIsTheOldestItKeeps() {
        this.write(2 * KEPT);

        assertThat(this.samples.reaches(KEPT * STEP)).isTrue();
        assertThat(this.samples.ago(KEPT * STEP)).isEqualTo(KEPT + 1);
    }

    /** Samples 1 up to {@code last}, the last written down now. */
    private void write(int last) {
        for (int value = 1; value <= last; value++) {
            this.samples.add(value);
        }
    }
}
