package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.BaseStats;
import td.stat.EnemyStat;
import td.stat.StatSheet;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HivemindTraitTest {

    private static final float PER_ALLY = 6f;
    private static final int MOST = 3;

    private static final int ALLIES = 25;

    private static float armorWith(HivemindTrait trait, int alliesNearby, int alliesOnBoard) {
        StatSheet sheet = new StatSheet(BaseStats.defaults(EnemyStat.class),
                accumulator -> trait.modifiers(new TraitContext(1f, alliesNearby, alliesOnBoard, 0)).applyTo(accumulator));
        return sheet.value(EnemyStat.ARMOR);
    }

    @Test
    void eachAllyNearbyAddsItsShareOfArmorUpToTheMost() {
        HivemindTrait near = HivemindTrait.near(PER_ALLY, MOST);
        float alone = armorWith(near, 0, 0);

        assertThat(armorWith(near, 2, 0) - alone).isEqualTo(2 * PER_ALLY);
        assertThat(armorWith(near, MOST + 4, MOST + 4) - alone).isEqualTo(MOST * PER_ALLY);
    }

    @Test
    void onTheBoardItCountsEveryEnemyThereNearOrNotUpToTheMost() {
        HivemindTrait board = HivemindTrait.onTheBoard(PER_ALLY, MOST);
        float alone = armorWith(board, 0, 0);

        assertThat(armorWith(board, 0, 2) - alone).isEqualTo(2 * PER_ALLY);
        assertThat(armorWith(board, 0, MOST + 4) - alone).isEqualTo(MOST * PER_ALLY);
    }

    @Test
    void aWholeHiveCountsEveryEnemyOnTheBoardWithNoCap() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob guard = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("guard").withBaseSpeed(0f)
                .withTraits(List.of(HivemindTrait.wholeHive(PER_ALLY))));
        float aloneArmor = guard.stats().value(EnemyStat.ARMOR);
        float aloneResist = guard.stats().value(EnemyStat.MAGIC_RESIST);
        for (int i = 0; i < ALLIES; i++) {
            EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("quick").withBaseSpeed(3f));
        }

        EnemyFixtures.tickEnemies(world, 1, 60);

        assertThat(world.enemies().liveNear(guard, TraitContext.ALLY_REACH_CELLS * world.getBoard().scale())).isZero();
        assertThat(guard.stats().value(EnemyStat.ARMOR) - aloneArmor).isEqualTo(ALLIES * PER_ALLY);
        assertThat(guard.stats().value(EnemyStat.MAGIC_RESIST) - aloneResist).isEqualTo(ALLIES * PER_ALLY);
    }

    @Test
    void aLiveMobCountsTheAlliesBesideItAndLosesTheBonusWhenTheyFall() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob drone = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("drone")
                .withTraits(List.of(HivemindTrait.near(PER_ALLY, MOST))));
        DefinedEnemyMob ally = EnemyFixtures.plainMob(world, 50, 1);
        float before = drone.stats().value(EnemyStat.ARMOR);
        EnemyFixtures.tickEnemies(world, 1, 1);
        float beside = drone.stats().value(EnemyStat.ARMOR);

        ally.doDamage(Damage.physical(ally.getHealth()));
        EnemyFixtures.tickEnemies(world, 2, 2);

        assertThat(beside - before).isEqualTo(PER_ALLY);
        assertThat(drone.stats().value(EnemyStat.ARMOR)).isEqualTo(before);
    }
}
