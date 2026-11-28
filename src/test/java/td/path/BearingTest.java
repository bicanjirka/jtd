package td.path;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class BearingTest {

    @Test
    void theBearingAlongPositiveXIsZero() {
        assertThat(Bearing.between(0, 0, 10, 0)).isCloseTo(0.0, within(1e-9));
    }

    @Test
    void theBearingIncreasesTowardPositiveY() {
        assertThat(Bearing.between(0, 0, 0, 10)).isCloseTo(Math.PI / 2, within(1e-9));
    }
}
