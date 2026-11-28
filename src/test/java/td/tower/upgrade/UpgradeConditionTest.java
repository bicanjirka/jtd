package td.tower.upgrade;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class UpgradeConditionTest {

    @Test
    void alwaysIsSatisfiedRegardlessOfTowerOrContextState() {
        GameWorld context = WorldFixtures.newWorld();
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 0, 0);

        assertThat(UpgradeCondition.always().isSatisfied(tower, context)).isTrue();
    }
}
