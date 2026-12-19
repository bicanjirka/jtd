package td.tower.burst;

import org.junit.jupiter.api.Test;
import td.effect.EffectCategory;
import td.effect.EffectKind;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class HexRosterTest {

    @Test
    void theKindsOfTheHexCategoryAreExactlyWhatTheHexesPutOn() {
        assertThat(Arrays.stream(EffectKind.values()).filter(kind -> kind.category() == EffectCategory.HEX))
                .containsExactlyInAnyOrderElementsOf(HexRoster.ALL.stream().map(Hex::kind).toList());
    }
}
