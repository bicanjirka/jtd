package td.stat;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StatRecorderTest {

    @Test
    void everyKindOfContributionToItsStatIsRecordedAsOneModifierAndOtherStatsAreIgnored() {
        StatModifier recorded = StatRecorder.of(EnemyStat.MOVE_SPEED, acc -> {
            acc.addFlat(EnemyStat.MOVE_SPEED, 2f);
            acc.multiply(EnemyStat.MOVE_SPEED, 0.5f);
            acc.capAtShareOfBase(EnemyStat.MOVE_SPEED, 0.75f);
            acc.add(EnemyStat.MOVE_SPEED, StatModifier.percent(0.2f));
            acc.addFlat(EnemyStat.ARMOR, 30f);
        });

        assertThat(recorded).isEqualTo(StatModifier.flat(2f).plus(StatModifier.times(0.5f))
                .plus(StatModifier.capAtShareOfBase(0.75f)).plus(StatModifier.percent(0.2f)));
    }
}
