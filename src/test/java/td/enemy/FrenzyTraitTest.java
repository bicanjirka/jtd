package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FrenzyTraitTest {

    @Test
    void aFrenzyRunsFasterByItsFactorAndBarerByItsPoints() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyDefinition armored = EnemyFixtures.simpleDefinition("armored").withHealthAndPrice(1000, 1).withArmor(100f)
                .withMagicResist(100f);
        DefinedEnemyMob calm = EnemyFixtures.liveMob(world, armored);
        DefinedEnemyMob frenzied = EnemyFixtures.liveMob(world, armored.withTraits(List.of(new FrenzyTrait(2f, 100f))));
        Damage physical = Damage.physical(DamageUnits.ofPoints(200f));
        Damage magic = Damage.magic(DamageUnits.ofPoints(200f));
        calm.doTick(1);
        frenzied.doTick(1);

        int calmTakes = calm.doDamage(physical).amount();
        int frenzyTakesPhysical = frenzied.doDamage(physical).amount();
        int frenzyTakesMagic = frenzied.doDamage(magic).amount();

        assertThat(calmTakes).isLessThan(physical.amount());
        assertThat(frenzyTakesPhysical).isEqualTo(physical.amount());
        assertThat(frenzyTakesMagic).isEqualTo(magic.amount());
        assertThat(frenzied.getSpeed()).isEqualTo(2 * calm.getSpeed());
    }
}
