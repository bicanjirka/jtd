package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class HurtMarksTraitTest {

    @Test
    void aStatThatFollowsItsHurtsKeepsWhatEachGaveWhenItIsHealed() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(), EnemyFixtures.simpleDefinition("hurt").withArmor(100f)
                .withTraits(List.of(HurtMarksTrait.percent(TraitTerm.ADRENALINE, EnemyStat.ARMOR, 0.07f))));
        mob.doDamage(Damage.magic(Math.round(mob.getHealth() * 0.35f)));

        mob.restoreHealth();

        assertThat(mob.inspect().stat(EnemyStat.ARMOR)).isCloseTo(121f, within(0.01f));
    }
}
