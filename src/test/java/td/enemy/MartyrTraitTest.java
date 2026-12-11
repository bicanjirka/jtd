package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MartyrTraitTest {

    @Test
    void fromItsPhaseOnItGoesWithoutItsArmorAndWalksFaster() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
                EnemyFixtures.simpleDefinition("martyr").withHealthAndPrice(1000, 1).withArmor(100f).withMagicResist(100f)
                        .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.9f, BoardMood.calm()))
                        .withTraits(List.of(new PhasedTrait(PhaseSpan.from(1), new MartyrTrait(100f, 100f, 2f)))));
        Damage physical = Damage.physical(DamageUnits.ofPoints(200f));
        Damage magic = Damage.magic(DamageUnits.ofPoints(200f));
        mob.doTick(1);
        float before = mob.getSpeed();
        int armored = mob.doDamage(physical).amount();

        mob.doTick(2);

        assertThat(armored).isLessThan(physical.amount());
        assertThat(mob.doDamage(physical).amount()).isEqualTo(physical.amount());
        assertThat(mob.doDamage(magic).amount()).isEqualTo(magic.amount());
        assertThat(mob.getSpeed()).isEqualTo(2 * before);
    }
}
