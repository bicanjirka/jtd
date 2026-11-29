package td.balance;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ContestantTest {

    @Test
    void theBestEffortMayBuyEverythingJudgedAndEveryOtherPlayerLessAndMustLose() {
        List<Contestant> contestants = Contestant.field(0);

        Contestant best = contestants.getFirst();
        assertThat(best.expect()).isEqualTo(Contestant.Expect.CLEARS);
        assertThat(contestants.stream().skip(1)).allSatisfy(other -> {
            assertThat(other.expect()).isEqualTo(Contestant.Expect.LOSES);
            assertThat(best.limits().types()).containsAll(other.limits().types());
            assertThat(best.limits().upgradable()).containsAll(other.limits().upgradable());
            assertThat(other.limits().upgradable().equals(best.limits().upgradable())
                    && other.limits().types().equals(best.limits().types())).isFalse();
        });
    }
}
