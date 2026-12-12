package td.wave;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoundDefinitionTest {

    @Test
    void aNegativeClearBonusIsRejected() {
        assertThatThrownBy(() -> RoundDefinition.of("walker").withClearBonus(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
