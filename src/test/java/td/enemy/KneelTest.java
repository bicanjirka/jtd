package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.KneelTemplate;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** An enemy that kneels once nearly dead, and is down to that health. */
class KneelTest {

    private static final int KNEEL = 20;
    private static final float RISEN = 0.4f;
    private static final KneelRule RISE = new KneelRule(new KneelTemplate(KNEEL), RISEN);

    private final DefinedEnemyMob mob = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
            EnemyFixtures.simpleDefinition("kneeler").withHealthAndPrice(900, 1).withTenacity(100f)
                    .withMechanics(List.of(RISE))
                    .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new HealthThresholdTrigger(0.1f),
                            new MechanicAction(RISE)))));
    private final EnemyClock clock = EnemyClock.of(this.mob);

    private void woundTo(float share) {
        this.mob.doDamage(Damage.physical(this.mob.getHealth() - DamageUnits.ofPoints(this.mob.getMaxHealthPoints() * share)));
    }

    @Test
    void aKneelHealsUpToItsShareAsItEndsAndIsNeverStartedAgain() {
        this.woundTo(0.05f);
        this.clock.tick(1);
        double stood = this.mob.getX();

        this.clock.tick(KNEEL - 1);
        float kneeling = this.mob.getHealthFraction();
        this.clock.tick(1);
        double rose = this.mob.getX();
        float risen = this.mob.getHealthFraction();
        this.woundTo(0.05f);
        this.clock.tick(1);

        assertThat(kneeling).isLessThan(0.1f);
        assertThat(rose).isEqualTo(stood);
        assertThat(risen).isEqualTo(RISEN, within(0.001f));
        assertThat(this.mob.hasEffect(EffectKind.KNEELING)).isFalse();
    }

    @Test
    void aFreezeNeitherBreaksNorLengthensAKneel() {
        this.woundTo(0.05f);
        this.clock.tick(1);
        this.mob.applyEffect(Effect.freeze(10 * KNEEL, DamageSink.none()));

        this.clock.tick(KNEEL - 1);
        boolean kneeling = this.mob.hasEffect(EffectKind.KNEELING);
        this.clock.tick(1);

        assertThat(kneeling).isTrue();
        assertThat(this.mob.getHealthFraction()).isEqualTo(RISEN, within(0.001f));
    }

    @Test
    void aMobKilledAsItsKneelEndsIsNotHealed() {
        this.woundTo(0.05f);
        this.clock.tick(KNEEL);
        this.mob.applyEffect(Effect.irradiated(100_000f, 20,
                damage -> this.mob.doDamage(damage, AttackProfile.none().asPeriodic())));

        this.clock.tick(1);

        assertThat(this.mob.hasEffect(EffectKind.KNEELING)).isFalse();
        assertThat(this.mob.getHealth()).isZero();
    }
}
