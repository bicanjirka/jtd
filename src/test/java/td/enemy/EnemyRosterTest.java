package td.enemy;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeEnemyMob;

import static org.assertj.core.api.Assertions.assertThat;

class EnemyRosterTest {

    private final EnemyRoster roster = new EnemyRoster();

    private static EnemyMob anEnemy() {
        return FakeEnemyMob.at(0, 0);
    }

    @Test
    void setEnemiesReplacesWhatGetEnemiesReturns() {
        EnemyMob[] enemies = {anEnemy()};

        this.roster.setEnemies(enemies);

        // content, not identity: getEnemies() returns a fresh copy
        assertThat(this.roster.getEnemies()).containsExactly(enemies);
    }

    @Test
    void addAppendsAnEnemyAndGrowsTheCount() {
        this.roster.setEnemies(new EnemyMob[]{anEnemy()});
        this.roster.setCount(1);
        EnemyMob reinforcement = anEnemy();

        this.roster.add(reinforcement);

        assertThat(this.roster.getEnemies()).hasSize(2).contains(reinforcement);
    }

    @Test
    void replaceSwapsOneEnemyForAnotherWithoutReportingAKill() {
        EnemyMob outgoing = anEnemy();
        this.roster.setEnemies(new EnemyMob[]{outgoing});
        this.roster.setCount(1);
        EnemyMob incoming = anEnemy();

        this.roster.replace(outgoing, incoming);

        assertThat(this.roster.getEnemies()).containsExactly(incoming);
        assertThat(this.roster.aliveCount()).isEqualTo(1);
    }

    @Test
    void reportingAnEndedWalkDecrementsTheAliveCount() {
        this.roster.setCount(3);
        FakeEnemyMob killed = FakeEnemyMob.at(0, 0);
        killed.invalidate();

        this.roster.reportEnded(killed);

        assertThat(this.roster.aliveCount()).isEqualTo(2);
    }

    @Test
    void clearingEveryEnemyZeroesTheCount() {
        this.roster.setEnemies(new EnemyMob[]{anEnemy()});
        this.roster.setCount(5);

        this.roster.clear();

        assertThat(this.roster.getEnemies()).isEmpty();
        assertThat(this.roster.aliveCount()).isZero();
    }
}
