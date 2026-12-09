package td.enemy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RankGrowthTest {

    // A Champion at 17 times a grunt puts the ranks between at 2, 5 and 10 times: one more sixteenth of the gap for
    // each square of the rank's place.
    private static final RankGrowth GROWTH = RankGrowth.of(17f);
    private static final List<Rank> LADDER = List.of(Rank.GRUNT, Rank.SOLDIER, Rank.VETERAN, Rank.ELITE, Rank.CHAMPION);

    private static RankedEnemy.Builder ladder() {
        return RankedEnemy.startingAt(EnemyDefinition.of("x", "X", 100, 4, 1f, BodyArchetype.CIRCLE), GROWTH);
    }

    @Test
    void aCurveReachesItsTopFactorAtChampionWhileBountyFollowsItsSquareRoot() {
        RankedEnemy ladder = ladder().build();

        assertThat(LADDER.stream().map(rank -> ladder.definitionFor(rank).baseHealth()))
                .containsExactly(100, 200, 500, 1000, 1700);
        assertThat(LADDER.stream().map(rank -> ladder.definitionFor(rank).price()))
                .containsExactly(4, (int) Math.round(4 * Math.sqrt(2)), (int) Math.round(4 * Math.sqrt(5)),
                        (int) Math.round(4 * Math.sqrt(10)), (int) Math.round(4 * Math.sqrt(17)));
    }

    @Test
    void aGrowingLadderGrowsTheRanksItSkipsAndKeepsWhatEachStepAdds() {
        RankedEnemy ladder = ladder().thenAt(Rank.VETERAN, e -> e.withDescription("veteran")).build();

        assertThat(ladder.definitionFor(Rank.SOLDIER).baseHealth()).isEqualTo(200);
        assertThat(ladder.definitionFor(Rank.SOLDIER).description()).isEmpty();
        assertThat(ladder.definitionFor(Rank.VETERAN).baseHealth()).isEqualTo(500);
        assertThat(ladder.effectiveRank(Rank.CHAMPION)).isEqualTo(Rank.CHAMPION);
        assertThat(ladder.definitionFor(Rank.CHAMPION).description()).isEqualTo("veteran");
        assertThat(ladder.definitionFor(Rank.CHAMPION).baseHealth()).isEqualTo(1700);
    }

    @Test
    void aStepsOwnHealthAndBountyOverrideTheGrowthForThatRankAlone() {
        RankedEnemy ladder = ladder().thenAt(Rank.VETERAN, e -> e.withHealthAndPrice(999, 50)).build();

        assertThat(ladder.definitionFor(Rank.VETERAN).baseHealth()).isEqualTo(999);
        assertThat(ladder.definitionFor(Rank.VETERAN).price()).isEqualTo(50);
        assertThat(ladder.definitionFor(Rank.ELITE).baseHealth()).isEqualTo(1000);
    }

    @Test
    void aSharperCurveKeepsTheLowRanksCloserToTheGruntAndTheChampionWhereItWas() {
        RankGrowth sharper = GROWTH.bending(3f);

        assertThat(sharper.healthAt(100, Rank.SOLDIER)).isEqualTo(125);
        assertThat(sharper.healthAt(100, Rank.VETERAN)).isEqualTo(300);
        assertThat(sharper.healthAt(100, Rank.CHAMPION)).isEqualTo(1700);
    }

    @Test
    void steppedHealthIsWrittenUpToChampionInTheCurvesPlace() {
        RankGrowth stepped = RankGrowth.stepped(130, 310, 720, 1500).paying(5, 6, 7, 8);
        RankedEnemy ladder = RankedEnemy.startingAt(EnemyDefinition.of("x", "X", 100, 4, 1f, BodyArchetype.CIRCLE),
                stepped).build();

        assertThat(LADDER.stream().map(rank -> ladder.definitionFor(rank).baseHealth()))
                .containsExactly(100, 130, 310, 720, 1500);
        assertThat(LADDER.stream().map(rank -> ladder.definitionFor(rank).price()))
                .containsExactly(4, 5, 6, 7, 8);
    }

    @Test
    void bountyWrittenRankByRankLeavesHealthOnItsCurve() {
        RankGrowth paying = GROWTH.paying(9, 10, 11, 12);

        assertThat(paying.healthAt(100, Rank.ELITE)).isEqualTo(1000);
        assertThat(paying.bountyAt(4, Rank.GRUNT)).isEqualTo(4);
        assertThat(paying.bountyAt(4, Rank.ELITE)).isEqualTo(11);
    }

    @Test
    void aLadderWrittenForOnlySomeRanksIsRejected() {
        assertThatThrownBy(() -> new RankGrowth(17f, 2f, List.of(1, 2), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aChampionNoTougherThanItsGruntIsRejected() {
        assertThatThrownBy(() -> RankGrowth.of(1f)).isInstanceOf(IllegalArgumentException.class);
    }
}
