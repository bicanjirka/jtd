package td.tower;

import org.junit.jupiter.api.Test;
import td.enemy.EnemyMob;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeTower;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.TowerFreeze;
import td.tower.sniper.SniperTower;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class FrozenTowerTest {

    private static final int THAWS = 40;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private void freeze(Tower tower, int from) {
        this.world.towerFreezes().freeze(tower.origin(), TowerFreeze.onPicked(0, 0, from, THAWS));
    }

    private static void tick(Tower tower, int from, int to) {
        for (int t = from; t <= to; t++) {
            tower.beginTick(t);
            tower.doTick(t);
        }
    }

    @Test
    void aFrozenTowerHoldsItsFireUntilItThaws() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 1, 1);
        EnemyFixtures.plainMob(this.world, 1000, 1);
        this.freeze(tower, 1);

        tick(tower, 1, THAWS - 1);
        boolean firedFrozen = !tower.kind().bulletsInFlight().isEmpty();
        tick(tower, THAWS, THAWS);

        assertThat(firedFrozen).isFalse();
        assertThat(tower.kind().bulletsInFlight()).isNotEmpty();
    }

    @Test
    void aShotInTheAirLandsThoughItsTowerFreezes() {
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(this.world, 1, 1);
        EnemyMob enemy = EnemyFixtures.plainMob(this.world, 1000, 1);
        int unhurt = enemy.getHealth();
        tick(tower, 1, 1);
        this.freeze(tower, 2);

        tick(tower, 2, THAWS - 1);

        assertThat(enemy.getHealth()).isLessThan(unhurt);
    }

    @Test
    void aFrozenTowerGivesOthersNothingUntilItThaws() {
        ComposedTower<FakeTower> giver = FakeTower.giving(this.world, 1, 1, TowerModifiers.range(0.5f));
        Tower other = TowerFixtures.sniper(this.world, 2, 1);
        this.freeze(giver, 1);

        boolean changedAsItFroze = giver.beginTick(1);
        boolean givesFrozen = !giver.buffFor(other).isNone();
        boolean changedAsItThawed = giver.beginTick(THAWS);

        assertThat(givesFrozen).isFalse();
        assertThat(giver.buffFor(other).isNone()).isFalse();
        assertThat(changedAsItFroze && changedAsItThawed).as("the towers it lights are told").isTrue();
    }
}
