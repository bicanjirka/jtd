package td.ui.number;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class NumberPressureTest {

    private static final int QUIET_REGION = 7;
    private static final int BUSY_REGION = 3;
    private static final double LONG_ENOUGH_TO_SETTLE = 1000;

    @Test
    void theBarStandsAtItsFloorOnAnEmptyBoard() {
        DamageNumberTuning tuning = DamageNumberTuning.defaults()
                .with(DamageNumberKnob.BAR_FLOOR, 4f).with(DamageNumberKnob.BAR_CEILING, 20f);
        NumberPressure pressure = new NumberPressure();

        pressure.step(new NumberAdmission.Air(), tuning, 1);

        assertThat(pressure.bar(QUIET_REGION, tuning)).isEqualTo(4f);
    }

    @Test
    void pressureRisesFastAndFallsSlowly() {
        DamageNumberTuning tuning = DamageNumberTuning.defaults();
        float rise = tuning.value(DamageNumberKnob.RISE_SECONDS);
        float fall = tuning.value(DamageNumberKnob.FALL_SECONDS);

        float up = NumberPressure.toward(0f, 1f, 0.2, rise, fall);
        float down = 1f - NumberPressure.toward(1f, 0f, 0.2, rise, fall);

        assertThat(up).isGreaterThan(down);
    }

    @Test
    void theBarFollowsTheMoreLoadedOfARegionAndTheBoard() {
        DamageNumberTuning tuning = DamageNumberTuning.defaults()
                .with(DamageNumberKnob.BAR_FLOOR, 0f).with(DamageNumberKnob.BAR_CEILING, 10f)
                .with(DamageNumberKnob.PER_REGION, 2f).with(DamageNumberKnob.BOARD, 4f);
        NumberAdmission.Air fullRegion = new NumberAdmission.Air();
        fullRegion.rising(1, BUSY_REGION);
        fullRegion.rising(2, BUSY_REGION);
        NumberAdmission.Air fullBoard = new NumberAdmission.Air();
        for (int region = 0; region < 4; region++) {
            fullBoard.rising(region, region);
        }
        NumberPressure regionLoaded = new NumberPressure();
        NumberPressure boardLoaded = new NumberPressure();

        regionLoaded.step(fullRegion, tuning, LONG_ENOUGH_TO_SETTLE);
        boardLoaded.step(fullBoard, tuning, LONG_ENOUGH_TO_SETTLE);

        assertThat(regionLoaded.bar(BUSY_REGION, tuning)).isCloseTo(10f, within(0.01f));
        assertThat(regionLoaded.bar(QUIET_REGION, tuning)).isCloseTo(10f * 2 / 4, within(0.01f));
        assertThat(boardLoaded.bar(QUIET_REGION, tuning)).isCloseTo(10f, within(0.01f));
    }
}
