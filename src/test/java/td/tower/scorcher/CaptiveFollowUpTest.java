package td.tower.scorcher;

import org.junit.jupiter.api.Test;
import td.zone.ZonePulse;

import static org.assertj.core.api.Assertions.assertThat;

class CaptiveFollowUpTest {

    @Test
    void armorAndPlatingAddForEachPointUpToTheMost() {
        CaptiveFollowUp melting = new CaptiveFollowUp(true, 0.01f, 0.5f, ZonePulse.Freeze.none());

        assertThat(CaptiveFollowUp.none().meltAt(100f)).isEqualTo(1f);
        assertThat(melting.meltAt(20f)).isEqualTo(1.2f);
        assertThat(melting.meltAt(1000f)).isEqualTo(1.5f);
    }
}
