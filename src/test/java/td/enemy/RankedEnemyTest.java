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
    void aBossRungIsWhatTheBossRankSpawnsAndCostsEveryLife() {
        RankedEnemy ladder = RankedEnemy.startingAt(GRUNT, RankGrowth.of(17f))
                .thenBoss(50, e -> e.withDescription("boss")).build();

        EnemyDefinition boss = ladder.definitionFor(Rank.BOSS);
        assertThat(ladder.effectiveRank(Rank.BOSS)).isEqualTo(Rank.BOSS);
        assertThat(boss.description()).isEqualTo("boss");
        assertThat(boss.baseHealth()).isEqualTo(ladder.definitionFor(Rank.CHAMPION).baseHealth());
        assertThat(boss.livesOnLeak()).isEqualTo(EnemyDefinition.ALL_LIVES);
        assertThat(ladder.definitionFor(Rank.CHAMPION).livesOnLeak()).isLessThan(EnemyDefinition.ALL_LIVES);
    }

    @Test
    void aCloneKeepsItsBossRung() {
        RankedEnemy clone = RankedEnemy.startingAt(GRUNT, RankGrowth.of(17f))
                .thenBoss(50, e -> e.withDescription("boss")).build()
                .cloneAs("y", e -> e.withArmor(10f));

        assertThat(clone.effectiveRank(Rank.BOSS)).isEqualTo(Rank.BOSS);
        assertThat(clone.definitionFor(Rank.BOSS).description()).isEqualTo("boss");
        assertThat(clone.definitionFor(Rank.BOSS).livesOnLeak()).isEqualTo(EnemyDefinition.ALL_LIVES);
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
