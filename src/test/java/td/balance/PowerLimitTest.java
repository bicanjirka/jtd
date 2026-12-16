package td.balance;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.enemy.BossPower;

import static org.assertj.core.api.Assertions.assertThat;

/** The most power a defence wins at, found from its verdicts alone. */
class PowerLimitTest {

    @ParameterizedTest(name = "losing from {0}")
    @ValueSource(ints = {37, 237})
    void theLimitWinsAndLiesWithinATwentiethBelowTheFirstPowerThatLoses(int loses) {
        int limit = PowerLimit.of(power -> power < loses).orElseThrow();

        assertThat(limit).isLessThan(loses).isGreaterThanOrEqualTo(loses - loses / 20 - 1);
    }

    @Test
    void aDefenceThatLosesAtEveryPowerHasNoLimit() {
        assertThat(PowerLimit.of(_ -> false)).isEmpty();
    }

    @Test
    void aDefenceThatWinsOnlyAtTheLeastPowerHasThatLimit() {
        assertThat(PowerLimit.of(power -> power <= BossPower.LEAST)).hasValue(BossPower.LEAST);
    }

    @Test
    void aDefenceThatWinsAtEveryPowerIsHeldToTheMostAScriptMayWrite() {
        assertThat(PowerLimit.of(_ -> true)).hasValue(BossPower.MOST);
    }
}
