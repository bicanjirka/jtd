package td.balance;

import org.junit.jupiter.api.Test;
import td.enemy.BossPower;

import static org.assertj.core.api.Assertions.assertThat;

/** The most power a defence wins at, found from its verdicts alone. */
class PowerLimitTest {

    @Test
    void theLimitWinsAndLiesWithinATwentiethBelowTheFirstPowerThatLoses() {
        int loses = 237;

        int limit = PowerLimit.of(power -> power < loses);

        assertThat(limit).isLessThan(loses).isGreaterThanOrEqualTo(loses - loses / 20 - 1);
    }

    @Test
    void aDefenceThatLosesAtEveryPowerIsHeldToTheLeastAScriptMayWrite() {
        assertThat(PowerLimit.of(_ -> false)).isEqualTo(BossPower.LEAST);
    }

    @Test
    void aDefenceThatWinsAtEveryPowerIsHeldToTheMostAScriptMayWrite() {
        assertThat(PowerLimit.of(_ -> true)).isEqualTo(BossPower.MOST);
    }
}
