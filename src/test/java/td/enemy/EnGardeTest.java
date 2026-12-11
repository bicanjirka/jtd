package td.enemy;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.EnGardeTemplate;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EnGardeTest {

    @Test
    void eachStanceAMobTakesAddsAStackForGoodAndABrokenOneAddsNone() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        EnemyClock clock = EnemyClock.over(world);
        Ability stance = new Ability(AbilityTerm.GUARD, new PeriodicTrigger(10),
                new ApplyEffectAction(new EnGardeTemplate(), new SelfTarget())).withCast(CastTime.focused(4));
        DefinedEnemyMob mob = EnemyFixtures.liveMob(world, EnemyFixtures.simpleDefinition("poser")
                .withAbilities(List.of(stance)));
        clock.tickTo(25);
        int twice = mob.effectStacks(EffectKind.EN_GARDE);

        clock.tickTo(31);
        mob.applyEffect(Effect.dazed(2, DamageSink.none()));
        clock.tickTo(37);

        assertThat(twice).isEqualTo(2);
        assertThat(mob.effectStacks(EffectKind.EN_GARDE)).isEqualTo(2);
    }
}
