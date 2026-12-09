package td.enemy;

import org.junit.jupiter.api.Test;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WholeHiveTraitTest {

    private static final float PER_ALLY = 3f;
    private static final int ALLIES = 25;

    @Test
    void aWholeHiveCountsEveryEnemyOnTheBoardWithNoCap() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob guard = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("guard").withBaseSpeed(0f)
                .withTraits(List.of(new WholeHiveTrait(PER_ALLY))));
        float aloneArmor = guard.stats().value(EnemyStat.ARMOR);
        float aloneResist = guard.stats().value(EnemyStat.MAGIC_RESIST);
        for (int i = 0; i < ALLIES; i++) {
            EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("runner").withBaseSpeed(3f));
        }

        EnemyFixtures.tickEnemies(world, 1, 60);

        assertThat(world.enemies().liveNear(guard, TraitContext.ALLY_REACH_CELLS * world.getBoard().scale())).isZero();
        assertThat(guard.stats().value(EnemyStat.ARMOR) - aloneArmor).isEqualTo(ALLIES * PER_ALLY);
        assertThat(guard.stats().value(EnemyStat.MAGIC_RESIST) - aloneResist).isEqualTo(ALLIES * PER_ALLY);
    }
}
