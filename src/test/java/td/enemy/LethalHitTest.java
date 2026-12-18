package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import static org.assertj.core.api.Assertions.assertThat;

class LethalHitTest {

    private static final float SHIELD_UNITS = 30_000f;

    private final DefinedEnemyMob mob = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
            EnemyFixtures.simpleDefinition("armored").withHealthAndPrice(900, 1).withArmor(300));

    @Test
    void aLethalHitBreaksTheShieldTakesEveryPointLeftPastArmorAndLeavesNoOverkill() {
        this.mob.applyEffect(Effect.shield(SHIELD_UNITS, 100, DamageSink.none()));
        int left = this.mob.getHealth();

        HitResult result = this.mob.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none());

        assertThat(this.mob.isDead()).isTrue();
        assertThat(result.landed().amount()).isEqualTo(left);
        assertThat(result.credited()).isEqualTo(left + (int) SHIELD_UNITS);
        assertThat(result.overkill()).isZero();
    }

    @Test
    void aLethalHitStopsAtAHealthFloorAndIsNoKill() {
        int floor = this.mob.getHealth() / 3;
        this.mob.life().health().holdAbove(floor);

        HitResult result = this.mob.takeHit(Damage.lethal(DamageType.PHYSICAL), AttackProfile.none().asPeriodic());

        assertThat(this.mob.isDead()).isFalse();
        assertThat(this.mob.getHealth()).isEqualTo(floor);
        assertThat(result.overkill()).isZero();
    }
}
