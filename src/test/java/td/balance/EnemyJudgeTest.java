package td.balance;

import org.junit.jupiter.api.Test;
import td.balance.EnemyMeter.Subject;
import td.enemy.Rank;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class EnemyJudgeTest {

    private static final String FRAIL = "frail";
    private static final EnemyJudge JUDGE = new EnemyJudge(Set.of(FRAIL));

    private static Subject subject(String kind, Rank rank, boolean unique) {
        return new Subject(EnemyMeter.NO_CONTENT, kind, rank, unique);
    }

    @Test
    void anEnemyWeighingLessThanTheWalkerOfItsRankBreachesTheFloorUnlessItsKindIsAllowedUnder() {
        assertThat(JUDGE.verdict(subject("plain", Rank.ELITE, false), 1.0)).isEqualTo(ReportPage.OK);
        assertThat(JUDGE.verdict(subject("plain", Rank.ELITE, false), 0.99)).startsWith("BREACH");
        assertThat(JUDGE.verdict(subject(FRAIL, Rank.ELITE, false), 0.5)).startsWith("ok:");
    }

    @Test
    void aBossOrAUniqueEnemyIsOnlyEstimatedHoweverLittleItWeighs() {
        assertThat(JUDGE.verdict(subject("plain", Rank.BOSS, false), 0.5)).isEqualTo("estimate");
        assertThat(JUDGE.verdict(subject("plain", Rank.GRUNT, true), 0.5)).isEqualTo("estimate");
    }

    @Test
    void theFairBountyIsTheWalkersTimesThePowerLessWhatSpawnsPaidAndNeverBelowNothing() {
        assertThat(EnemyJudge.fairBounty(4, 2.5, 3)).isEqualTo(4 * 2.5 - 3);
        assertThat(EnemyJudge.fairBounty(4, 2.5, Double.NaN)).isEqualTo(4 * 2.5);
        assertThat(EnemyJudge.fairBounty(4, 2.5, -2)).isEqualTo(4 * 2.5);
        assertThat(EnemyJudge.fairBounty(4, 0.5, 30)).isZero();
    }
}
