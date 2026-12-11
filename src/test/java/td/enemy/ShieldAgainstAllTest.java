package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.ShieldTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class ShieldAgainstAllTest {

    @Test
    void aShieldAgainstAllHoldsDamageOverTimeAndHitsThatPierceUntilItBreaks() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
                EnemyFixtures.simpleDefinition("warded").withHealthAndPrice(900, 1));
        mob.applyEffect(ShieldTemplate.ofHealthAgainstAll(0.5f).sizedFor(900, 0f).toEffect(DamageSink.none()));
        int before = mob.getHealth();
        Damage quarter = Damage.magic(before / 4);

        mob.doDamage(quarter, AttackProfile.none().asPeriodic());
        mob.doDamage(quarter, AttackProfile.none().asShadow());
        int behindIt = mob.getHealth();
        mob.doDamage(quarter, AttackProfile.none().asPeriodic());

        assertThat(behindIt).isEqualTo(before);
        assertThat(mob.getHealth()).isEqualTo(before - quarter.amount());
    }
}
