package td.balance;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Which nodes the report leaves to be priced by hand, and which it calls out, by how they speed up the kill of one enemy. */
class CountersTest {

    private static final String HEALING = BenchEnemy.MENDING.id();
    private static final int CHAMPION = CounterMeter.CHAMPION_HEALTH;
    private static final int BOSS = CounterMeter.BOSS_HEALTH;

    @Test
    void aNodeThatOnlySpeedsTheKillOfAHealingEnemyIsACounterAndKeepsItsPrice() {
        Counters counters = Counters.of(List.of(
                fight(BenchEnemy.PLAIN.id(), CHAMPION, 0, 1), fight(BenchEnemy.PLAIN.id(), BOSS, 0, 1),
                fight(HEALING, CHAMPION, 0, 1.3), fight(HEALING, BOSS, 0, 1.3)));

        assertThat(counters.answer("T", "node")).hasValueSatisfying(verdict -> assertThat(verdict).startsWith("COUNTER"));
        assertThat(counters.runaway("T", "node")).isEmpty();
    }

    @Test
    void aNodeThatSpeedsEveryKillIsNoCounter() {
        Counters counters = Counters.of(List.of(
                fight(BenchEnemy.PLAIN.id(), CHAMPION, 0, 2.5), fight(BenchEnemy.PLAIN.id(), BOSS, 0, 2.5),
                fight(HEALING, CHAMPION, 0, 2.9), fight(HEALING, BOSS, 0, 2.9)));

        assertThat(counters.answer("T", "node")).isEmpty();
        assertThat(counters.runaway("T", "node")).isEmpty();
    }

    @Test
    void aNodeThatMoreThanHalvesTheKillOfAHealingBossRunsAwayWhateverItDoesToAPlainOne() {
        Stream.of(1.0, 1.4).forEach(onPlain -> {
            Counters counters = Counters.of(List.of(
                    fight(BenchEnemy.PLAIN.id(), CHAMPION, 0, onPlain), fight(BenchEnemy.PLAIN.id(), BOSS, 0, onPlain),
                    fight(HEALING, CHAMPION, 0, onPlain), fight(HEALING, BOSS, 0, 2.2 * onPlain)));

            assertThat(counters.runaway("T", "node")).isPresent();
        });
    }

    @Test
    void aNodeThatTurnsAHealingBossThatGotThroughIntoOneThatDiesRunsAway() {
        Counters counters = Counters.of(List.of(fight(BenchEnemy.PLAIN.id(), BOSS, 0, 1), fight(HEALING, BOSS, 0.4, 1.5)));

        assertThat(counters.runaway("T", "node")).isPresent();
    }

    @Test
    void aNodeIsJudgedInEachWholeBuildAgainstAPlainEnemyFoughtByThatBuild() {
        Counters counters = Counters.of(List.of(
                fight("quiet", BenchEnemy.PLAIN.id(), CHAMPION, 0, 1), fight("quiet", HEALING, CHAMPION, 0, 1.4),
                fight("loud", BenchEnemy.PLAIN.id(), CHAMPION, 0, 1.4), fight("loud", HEALING, CHAMPION, 0, 1.4)));

        assertThat(counters.answer("T", "node")).hasValueSatisfying(verdict -> assertThat(verdict).contains("quiet"));
    }

    private static List<String> fight(String enemy, int health, double leftWithout, double faster) {
        return fight("whole", enemy, health, leftWithout, faster);
    }

    private static List<String> fight(String whole, String enemy, int health, double leftWithout, double faster) {
        return List.of("T", "node", whole, enemy, String.valueOf(health), "10", "0", "10", String.valueOf(leftWithout),
                String.valueOf(faster));
    }
}
