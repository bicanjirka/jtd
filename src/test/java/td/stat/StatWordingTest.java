package td.stat;

import org.junit.jupiter.api.Test;
import td.tower.TowerStatRow;

import static org.assertj.core.api.Assertions.assertThat;

class StatWordingTest {

    private static final StatWording WORDING = new StatWording(32);

    @Test
    void aRateReadsAsTheSecondsBetweenTwoOnlyWhenItStartsUnderOneASecondWhateverItIsNow() {
        assertThat(WORDING.read(TowerStatRow.FIRE_RATE, 0.25f, 0.25f).text()).isEqualTo("every 4 s");
        assertThat(WORDING.read(TowerStatRow.FIRE_RATE, 2f, 0.25f).text()).isEqualTo("every 0.5 s");
        assertThat(WORDING.read(TowerStatRow.FIRE_RATE, 0.5f, 2f).text()).isEqualTo("0.5 /s");
        assertThat(WORDING.read(TowerStatRow.FIRE_RATE, 0f, 0.25f).text()).isEqualTo("never");
    }

    @Test
    void theSecondsBetweenTwoComeWithTheRateTheyStandFor() {
        assertThat(WORDING.read(TowerStatRow.FIRE_RATE, 0.25f).meaning()).contains("· 0.25 /s");
    }
}
