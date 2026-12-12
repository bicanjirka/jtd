package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecklessTraitTest {

    @Test
    void aRecklessEnemyGoesWithoutItsArmorAndWalksFaster() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyDefinition armored = EnemyFixtures.simpleDefinition("armored").withHealthAndPrice(1000, 1).withArmor(100f)
                .withMagicResist(100f);
        DefinedEnemyMob plain = EnemyFixtures.liveMob(world, armored);
        DefinedEnemyMob reckless = EnemyFixtures.liveMob(world, armored.withTraits(List.of(new RecklessTrait(TraitTerm.MARTYR, 100f, 100f, 2f))));
        Damage physical = Damage.physical(DamageUnits.ofPoints(200f));
        Damage magic = Damage.magic(DamageUnits.ofPoints(200f));
        plain.doTick(1);
        reckless.doTick(1);

        int plainTakes = plain.doDamage(physical).amount();
        int recklessTakesPhysical = reckless.doDamage(physical).amount();
        int recklessTakesMagic = reckless.doDamage(magic).amount();

        assertThat(plainTakes).isLessThan(physical.amount());
        assertThat(recklessTakesPhysical).isEqualTo(physical.amount());
        assertThat(recklessTakesMagic).isEqualTo(magic.amount());
        assertThat(reckless.getSpeed()).isEqualTo(2 * plain.getSpeed());
    }
}
