package td.wave;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoundDefinitionTest {

    @Test
    void aPayBelowNothingOrAboveTheMostIsRejected() {
        assertThatThrownBy(() -> RoundDefinition.of("walker").paying(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RoundDefinition.of("walker").paying(RoundDefinition.MOST_PAY + 1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
