package td.ui.tower;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TowerGlowArtTest {

    @Test
    void aJammedTowersGlowGrowsWithItsJam() {
        TowerGlowArt.JamGlow light = TowerGlowArt.JamGlow.of(0.1f);
        TowerGlowArt.JamGlow hard = TowerGlowArt.JamGlow.of(1f);

        assertThat(hard.coat().reach()).isGreaterThan(light.coat().reach());
        assertThat(hard.alpha()).isGreaterThan(light.alpha());
    }
}
