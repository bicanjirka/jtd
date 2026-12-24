package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class EnemyRosterTest {

    private final GameWorld world = WorldFixtures.newWorld();
    private final EnemyRoster roster = new EnemyRoster();

    private EnemyMob anEnemy() {
        return EnemyFixtures.plainMob(this.world, 50, 3);
    }

    @Test
    void setEnemiesReplacesWhatGetEnemiesReturns() {
        EnemyMob[] enemies = {this.anEnemy()};

        this.roster.setEnemies(enemies);

        // content, not identity: getEnemies() returns a fresh copy
        assertThat(this.roster.getEnemies()).containsExactly(enemies);
    }

    @Test
    void addAppendsAnEnemyAndGrowsTheCount() {
        this.roster.setEnemies(new EnemyMob[]{this.anEnemy()});
        this.roster.setCount(1);
        EnemyMob reinforcement = this.anEnemy();

        this.roster.add(reinforcement);

        assertThat(this.roster.getEnemies()).hasSize(2).contains(reinforcement);
    }

    @Test
    void replaceSwapsOneEnemyForAnotherWithoutReportingAKill() {
        EnemyMob outgoing = this.anEnemy();
        this.roster.setEnemies(new EnemyMob[]{outgoing});
        this.roster.setCount(1);
        EnemyMob incoming = this.anEnemy();

        this.roster.replace(outgoing, incoming);

        assertThat(this.roster.getEnemies()).containsExactly(incoming);
        assertThat(this.roster.aliveCount()).isEqualTo(1);
    }

    @Test
    void reportingAnEndedWalkDecrementsTheAliveCount() {
        EnemyMob killed = this.anEnemy();
        this.roster.setEnemies(new EnemyMob[]{killed});
        this.roster.setCount(3);
        killed.doDamage(Damage.physical(1_000_000));

        this.roster.reportEnded(killed);

        assertThat(this.roster.aliveCount()).isEqualTo(2);
    }

    @Test
    void clearingEveryEnemyZeroesTheCount() {
        this.roster.setEnemies(new EnemyMob[]{this.anEnemy()});
        this.roster.setCount(5);

        this.roster.clear();

        assertThat(this.roster.getEnemies()).isEmpty();
        assertThat(this.roster.aliveCount()).isZero();
    }
}
