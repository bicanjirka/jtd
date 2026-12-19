package td.balance;

import org.junit.jupiter.api.Test;
import td.balance.BenchLane.Duel;

import static org.assertj.core.api.Assertions.assertThat;

/** How two fights against one enemy are set against each other. */
class BenchDuelTest {

    @Test
    void holdingAnEnemyThatGetsThroughUnderFireForLongerIsNoSlowerKill() {
        Duel longer = new Duel(false, 80, 0.5);
        Duel shorter = new Duel(false, 40, 0.5);

        assertThat(longer.timesAsFastAs(shorter)).isEqualTo(1);
    }

    @Test
    void anEnemyThatDiesInsteadOfGettingThroughIsKilledFasterHoweverLongItTakes() {
        Duel killed = new Duel(true, 90, 0);
        Duel through = new Duel(false, 45, 0.5);

        assertThat(killed.timesAsFastAs(through)).isEqualTo(2);
        assertThat(through.timesAsFastAs(killed)).isEqualTo(0.5);
    }

    @Test
    void anEnemyThatDiesBothTimesIsJudgedByHowSoon() {
        assertThat(new Duel(true, 10, 0).timesAsFastAs(new Duel(true, 15, 0))).isEqualTo(1.5);
    }

    @Test
    void anEnemyThatHealsAllItLosesBothTimesIsKilledNoFaster() {
        Duel untouched = new Duel(false, 50, 1);

        assertThat(untouched.timesAsFastAs(new Duel(false, 40, 1))).isEqualTo(1);
        assertThat(new Duel(false, 50, 0.95).timesAsFastAs(untouched)).isEqualTo(1);
    }
}
