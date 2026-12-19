package td.enemy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageMix;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class TrueDamageTest {

    private static final int POINTS = 120;

    private static DamageMix only(DamageType type, long units) {
        return type == DamageType.PHYSICAL ? new DamageMix(units, 0L) : new DamageMix(0L, units);
    }

    private static DefinedEnemyMob hardened() {
        return EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
                EnemyFixtures.simpleDefinition("hardened").withHealthAndPrice(100_000, 1).withArmor(150f)
                        .withMagicResist(150f).withPlating(20f).withInsulation(20f).withResilience(-50f)
                        .withBase(EnemyStat.PHYSICAL_DAMAGE_TAKEN, 1.7f).withBase(EnemyStat.MAGIC_DAMAGE_TAKEN, 0.4f)
                        .withBase(EnemyStat.PERIODIC_DAMAGE_TAKEN, 2.5f));
    }

    @ParameterizedTest
    @EnumSource(DamageType.class)
    void aTrueHitLandsAsItsPointsWhateverTheEnemysCritResistPlatingAndDamageTaken(DamageType type) {
        DefinedEnemyMob mob = hardened();
        int before = mob.getHealth();

        HitResult hit = mob.takeHit(Damage.trueDamage(type, DamageUnits.ofPoints(POINTS)),
                AttackProfile.none().withCritMultiplier(3f).withGuaranteedCrit());
        int afterHit = mob.getHealth();
        mob.takeHit(Damage.trueDamage(type, DamageUnits.ofPoints(POINTS)), AttackProfile.none().asPeriodic());

        assertThat(before - afterHit).isEqualTo(DamageUnits.ofPoints(POINTS));
        assertThat(hit.critical()).isFalse();
        assertThat(afterHit - mob.getHealth()).isEqualTo(DamageUnits.ofPoints(POINTS));
    }

    @ParameterizedTest
    @EnumSource(DamageType.class)
    void theLevelCountsATrueHitUnderItsTypeAndOnlyThatHitAsTrue(DamageType type) {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 100_000, 1);

        mob.takeHit(new Damage(300, type), AttackProfile.none());
        mob.takeHit(Damage.trueDamage(type, 500), AttackProfile.none());

        assertThat(world.damageTally().count().mix()).isEqualTo(only(type, 800L));
        assertThat(world.damageTally().count().pure()).isEqualTo(only(type, 500L));
    }

    @ParameterizedTest
    @EnumSource(DamageType.class)
    void aShieldStillHoldsWhatItCanOfATrueHitAndTheRestLandsWhole(DamageType type) {
        DefinedEnemyMob mob = hardened();
        mob.applyEffect(Effect.shield(DamageUnits.ofPoints(POINTS / 4f), 100, DamageSink.none()));
        int before = mob.getHealth();

        HitResult hit = mob.takeHit(Damage.trueDamage(type, DamageUnits.ofPoints(POINTS)), AttackProfile.none());

        assertThat(hit.absorbed()).isEqualTo(DamageUnits.ofPoints(POINTS / 4f));
        assertThat(before - mob.getHealth()).isEqualTo(DamageUnits.ofPoints(POINTS) - hit.absorbed());
    }
}
