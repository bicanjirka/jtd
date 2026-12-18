package td.tower.targeting;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.fixtures.FakeEnemyMob;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HuntedFirstSelectorTest {

    @Test
    void anEliteBeatsAGruntFurtherAlong() {
        EnemyMob grunt = FakeEnemyMob.at(0, 0).withProgression(900);
        EnemyMob elite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE).withProgression(300);

        assertThat(new HuntedFirstSelector().selectFrom(List.of(grunt, elite))).contains(elite);
    }

    @Test
    void aChampionIsHuntedFirstAndAmongTheHuntedTheFurthestWins() {
        EnemyMob grunt = FakeEnemyMob.at(0, 0).withProgression(900);
        EnemyMob elite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE).withProgression(300);
        EnemyMob champion = FakeEnemyMob.at(0, 0).ranked(Rank.CHAMPION).withProgression(400);

        assertThat(new HuntedFirstSelector().selectFrom(List.of(grunt, elite, champion))).contains(champion);
    }

    @Test
    void aBossIsHuntedFirstAsAnEliteIs() {
        EnemyMob boss = FakeEnemyMob.at(0, 0).ranked(Rank.BOSS).withProgression(100);
        EnemyMob elite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE).withProgression(900);
        EnemyMob grunt = FakeEnemyMob.at(0, 0).withProgression(900);

        assertThat(new HuntedFirstSelector().selectFrom(List.of(grunt, boss))).contains(boss);
        assertThat(new HuntedFirstSelector().selectFrom(List.of(boss, elite))).contains(elite);
    }

    @Test
    void withNoneHuntedTheFurthestAlongWins() {
        EnemyMob behind = FakeEnemyMob.at(0, 0).withProgression(10);
        EnemyMob ahead = FakeEnemyMob.at(0, 0).withProgression(20);

        assertThat(new HuntedFirstSelector().selectFrom(List.of(behind, ahead))).contains(ahead);
    }
}
