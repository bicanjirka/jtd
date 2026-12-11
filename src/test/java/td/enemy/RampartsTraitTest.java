package td.enemy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RampartsTraitTest {

    @ParameterizedTest
    @EnumSource(names = {"FREEZE", "DAZED"})
    void platingAndInsulationStandUntilItIsStopped(EffectKind stop) {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
                EnemyFixtures.simpleDefinition("fort").withTraits(List.of(new RampartsTrait(3f))));
        int physical = mob.doDamage(Damage.physical(DamageUnits.ofPoints(10f))).amount();
        int magic = mob.doDamage(Damage.magic(DamageUnits.ofPoints(10f))).amount();

        mob.applyEffect(stop == EffectKind.FREEZE ? Effect.freeze(100, DamageSink.none()) : Effect.dazed(100, DamageSink.none()));
        int physicalStopped = mob.doDamage(Damage.physical(DamageUnits.ofPoints(10f))).amount();
        int magicStopped = mob.doDamage(Damage.magic(DamageUnits.ofPoints(10f))).amount();

        assertThat(physical).isEqualTo(magic).isEqualTo(DamageUnits.ofPoints(7f));
        assertThat(physicalStopped).isEqualTo(magicStopped).isEqualTo(DamageUnits.ofPoints(10f));
    }
}
