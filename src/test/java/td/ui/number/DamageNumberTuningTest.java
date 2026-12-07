package td.ui.number;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DamageNumberTuningTest {

    private static DamageNumberTuning read(DamageNumberTuning from, String text) {
        return switch (from.reading(text)) {
            case TuningReading.Read read -> read.tuning();
            case TuningReading.Refused refused -> throw new AssertionError(refused.problem());
        };
    }

    private static String problem(String text) {
        return switch (DamageNumberTuning.defaults().reading(text)) {
            case TuningReading.Read read -> throw new AssertionError("read " + read.tuning());
            case TuningReading.Refused refused -> refused.problem();
        };
    }

    @Test
    void aTypedKnobChangesOnlyThatKnob() {
        DamageNumberTuning before = DamageNumberTuning.defaults().with(DamageNumberKnob.PER_ENEMY, 5f);

        DamageNumberTuning after = read(before, "enemy=3");

        assertThat(after.value(DamageNumberKnob.PER_ENEMY)).isEqualTo(3f);
        assertThat(after.with(DamageNumberKnob.PER_ENEMY, 5f)).isEqualTo(before);
    }

    @Test
    void offLiftsACapAndIsRefusedWhereThereIsNone() {
        DamageNumberTuning lifted = read(DamageNumberTuning.defaults(), "enemy=off");

        assertThat(lifted.value(DamageNumberKnob.PER_ENEMY)).isInfinite();
        assertThat(problem("board=off")).contains("board");
    }

    @Test
    void aValueOutOfRangeOrAnUnknownWordIsRefusedByName() {
        float tooMany = DamageNumberKnob.PER_REGION.most() + 1;

        assertThat(problem("region=" + tooMany)).contains("region");
        assertThat(problem("region=x")).contains("region");
        assertThat(problem("loudness=3")).contains("loudness");
    }

    @Test
    void theTextItWritesReadsBackTheSame() {
        DamageNumberTuning tuned = DamageNumberTuning.defaults()
                .with(DamageNumberKnob.PER_ENEMY, Float.POSITIVE_INFINITY)
                .with(DamageNumberKnob.RISE_SECONDS, 0.45f)
                .with(DamageNumberKnob.BOARD, 12f);

        DamageNumberTuning readBack = read(DamageNumberTuning.defaults(), tuned.text());

        assertThat(readBack).isEqualTo(tuned);
    }
}
