package td.stat;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StatSheetTest {

    @Test
    void anUnmodifiedStatResolvesToItsBase() {
        StatSheet sheet = new StatSheet(BaseStats.defaults(EnemyStat.class).with(EnemyStat.ARMOR, 25f), accumulator -> {
        });

        assertThat(sheet.value(EnemyStat.ARMOR)).isEqualTo(25f);
        assertThat(sheet.value(EnemyStat.PHYSICAL_DAMAGE_TAKEN)).isEqualTo(1f);
    }

    @Test
    void aResolvedValueIsClampedToItsStatsRange() {
        StatSheet sheet = new StatSheet(BaseStats.defaults(EnemyStat.class), accumulator -> {
            accumulator.multiply(EnemyStat.PHYSICAL_DAMAGE_TAKEN, 0f);
            accumulator.add(EnemyStat.RESILIENCE, StatModifier.flat(500f));
        });

        assertThat(sheet.value(EnemyStat.PHYSICAL_DAMAGE_TAKEN)).isEqualTo(0.1f);
        assertThat(sheet.value(EnemyStat.RESILIENCE)).isEqualTo(100f);
    }

    @Test
    void valuesStayCachedUntilInvalidated() {
        float[] armor = {10f};
        StatSheet sheet = new StatSheet(BaseStats.defaults(EnemyStat.class),
                accumulator -> accumulator.add(EnemyStat.ARMOR, StatModifier.flat(armor[0])));
        assertThat(sheet.value(EnemyStat.ARMOR)).isEqualTo(10f);

        armor[0] = 30f;

        assertThat(sheet.value(EnemyStat.ARMOR)).isEqualTo(10f);
        sheet.invalidate();
        assertThat(sheet.value(EnemyStat.ARMOR)).isEqualTo(30f);
    }

    @Test
    void aContributionThatEndsLeavesNothingBehindOnTheNextResolve() {
        StatModifier[] armor = {StatModifier.flat(10f).plus(StatModifier.percent(0.5f)).plus(StatModifier.times(2f))
                .plus(StatModifier.capAtShareOfBase(0.5f)).plus(StatModifier.setTo(3f))};
        StatSheet sheet = new StatSheet(BaseStats.defaults(EnemyStat.class).with(EnemyStat.ARMOR, 20f),
                accumulator -> accumulator.add(EnemyStat.ARMOR, armor[0]));
        sheet.value(EnemyStat.ARMOR);

        armor[0] = StatModifier.none();
        sheet.invalidate();

        assertThat(sheet.value(EnemyStat.ARMOR)).isEqualTo(20f);
    }
}
