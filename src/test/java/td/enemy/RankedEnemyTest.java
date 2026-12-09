package td.enemy;

import org.junit.jupiter.api.Test;
import td.util.GameStartupException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RankedEnemyTest {

    private static final EnemyDefinition GRUNT = EnemyDefinition.of("x", "X", 100, 4, 1f, BodyArchetype.CIRCLE);

    @Test
    void aGrowingLadderStopsAtChampion() {
        RankedEnemy ladder = RankedEnemy.startingAt(GRUNT, RankGrowth.of(17f)).build();

        assertThat(ladder.effectiveRank(Rank.BOSS)).isEqualTo(Rank.CHAMPION);
        assertThat(ladder.definitionFor(Rank.BOSS)).isEqualTo(ladder.definitionFor(Rank.CHAMPION));
    }

    @Test
    void authoringABossStepIsRefused() {
        RankedEnemy.Builder grown = RankedEnemy.startingAt(GRUNT, RankGrowth.of(17f));
        RankedEnemy.Builder written = RankedEnemy.startingAt(GRUNT).thenAt(Rank.SOLDIER, e -> e)
                .thenAt(Rank.VETERAN, e -> e).thenAt(Rank.ELITE, e -> e).thenAt(Rank.CHAMPION, e -> e);

        assertThatThrownBy(() -> grown.thenAt(Rank.BOSS, e -> e)).isInstanceOf(GameStartupException.class);
        assertThatThrownBy(() -> written.thenAt(Rank.BOSS, e -> e)).isInstanceOf(GameStartupException.class);
    }

    @Test
    void aCappedLadderGivesItsTopRankForEveryHigherRequest() {
        RankedEnemy ladder = RankedEnemy.startingAt(GRUNT, RankGrowth.of(17f))
                .thenAt(Rank.VETERAN, e -> e.withDescription("veteran"))
                .thenAt(Rank.ELITE, e -> e.withDescription("elite"))
                .build()
                .cappedAt(Rank.VETERAN);

        assertThat(ladder.effectiveRank(Rank.SOLDIER)).isEqualTo(Rank.SOLDIER);
        for (Rank above : new Rank[] {Rank.VETERAN, Rank.ELITE, Rank.CHAMPION, Rank.BOSS}) {
            assertThat(ladder.effectiveRank(above)).isEqualTo(Rank.VETERAN);
            assertThat(ladder.definitionFor(above).description()).isEqualTo("veteran");
        }
    }
}
