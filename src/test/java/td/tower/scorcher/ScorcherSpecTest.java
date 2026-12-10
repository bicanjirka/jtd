package td.tower.scorcher;

import org.junit.jupiter.api.Test;
import td.tower.targeting.Viewpoint;

import static org.assertj.core.api.Assertions.assertThat;

class ScorcherSpecTest {

    private final ScorcherSpec bare = ScorcherSpec.from(new Viewpoint(0, 0, 100, 32));

    @Test
    void theBurningPickIsTheOneItsRulesCarry() {
        assertThat(this.bare.burningPick()).isEqualTo(BurningPick.NONE);
        assertThat(this.bare.withHeatstroke().burningPick()).isEqualTo(BurningPick.HEATSTROKE);
        assertThat(this.bare.withMeltdown(0.01f, 1f).burningPick()).isEqualTo(BurningPick.MELTDOWN);
        assertThat(this.bare.withThermalShock(1.5f).burningPick()).isEqualTo(BurningPick.THERMAL_SHOCK);
    }

    @Test
    void meltdownAddsForEachPointUpToItsMost() {
        ScorcherSpec melting = this.bare.withMeltdown(0.01f, 0.5f);

        assertThat(this.bare.meltdownAt(100f)).isEqualTo(1f);
        assertThat(melting.meltdownAt(20f)).isEqualTo(1.2f);
        assertThat(melting.meltdownAt(1000f)).isEqualTo(1.5f);
    }
}
