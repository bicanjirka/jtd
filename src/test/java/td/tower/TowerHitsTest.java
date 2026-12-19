package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.enemy.EnemyMob;
import td.fixtures.EnemyFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.sniper.SniperTower;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

/** In the tower's package so it can land hits through its parts. */
class TowerHitsTest {

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 2, 3);
    private final EnemyMob enemy = EnemyFixtures.plainMob(this.world, 1000, 5);

    @Test
    void theBiggestHitIsTheMostOneHitLandedAndNeverATickOfPeriodicDamage() {
        this.tower.parts().hits().land(this.enemy, Damage.physical(300), AttackProfile.none());
        this.tower.parts().hits().land(this.enemy, Damage.physical(700), AttackProfile.none());
        this.tower.parts().hits().land(this.enemy, Damage.physical(200), AttackProfile.none());
        this.tower.parts().hits().dealPeriodic(this.enemy, Damage.physical(5000));

        TowerTally tally = this.tower.record().tally();

        assertThat(tally.damageDealt()).isEqualTo(300 + 700 + 200 + 5000);
        assertThat(tally.bests().hit()).isEqualTo(700);
    }
}
