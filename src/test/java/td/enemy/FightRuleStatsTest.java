package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.OptionalDouble;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** What a rule of a mob's fight tells its body: how fast it may walk, how much of a hit it takes, how low it may fall. */
class FightRuleStatsTest {

    private static final int HIT = 4000;
    private static final float QUARTER = 0.25f;
    private static final int TICKS = 10;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    @Test
    void aMobTakingAQuarterLosesAQuarterOfAHitAndOfADamageOverTimeTick() {
        DefinedEnemyMob mob = EnemyFixtures.plainMob(this.world, 1000, 0);
        mob.stats().guarded(FightGuard.butTrue(QUARTER));

        HitResult hit = mob.takeHit(Damage.physical(HIT), AttackProfile.none());
        HitResult spell = mob.takeHit(Damage.magic(HIT), AttackProfile.none());
        HitResult tick = mob.takeHit(Damage.magic(HIT), AttackProfile.none().asPeriodic());

        assertThat(hit.landed()).isEqualTo(Damage.physical(HIT / 4));
        assertThat(spell.landed()).isEqualTo(Damage.magic(HIT / 4));
        assertThat(tick.landed()).isEqualTo(Damage.magic(HIT / 4));
    }

    @Test
    void aMobPacedUnderItsSpeedWalksThePace() {
        DefinedEnemyMob mob = EnemyFixtures.plainMob(this.world, 100, 0);
        float pace = mob.getSpeed() / 2;
        double start = mob.distanceToExit();
        mob.stats().paced(OptionalDouble.of(pace));

        EnemyFixtures.tickEnemies(this.world, 1, TICKS);

        assertThat(start - mob.distanceToExit()).isCloseTo(pace * TICKS, within(1e-3));
    }

    @Test
    void aMobFrozenAndPacedDoesNotWalk() {
        DefinedEnemyMob mob = EnemyFixtures.plainMob(this.world, 100, 0);
        mob.stats().paced(OptionalDouble.of(mob.getSpeed() / 2));
        mob.applyEffect(Effect.freeze(100, DamageSink.none()));
        double start = mob.distanceToExit();

        EnemyFixtures.tickEnemies(this.world, 1, TICKS);

        assertThat(mob.distanceToExit()).isEqualTo(start);
    }

    @Test
    void aFlooredMobIsTakenNoLowerByHitsOrDamageOverTimeAndDiesAsAnyOnceFreed() {
        DefinedEnemyMob mob = EnemyFixtures.plainMob(this.world, 100, 0);
        int floor = mob.getHealth() / 3;
        mob.life().health().holdAbove(floor);

        mob.takeHit(Damage.physical(mob.getHealth()), AttackProfile.none());
        mob.takeHit(Damage.magic(mob.getHealth()), AttackProfile.none().asPeriodic());
        int held = mob.getHealth();
        mob.life().health().holdAbove(0);
        mob.takeHit(Damage.physical(mob.getHealth()), AttackProfile.none());

        assertThat(held).isEqualTo(floor);
        assertThat(mob.isDead()).isTrue();
    }
}
