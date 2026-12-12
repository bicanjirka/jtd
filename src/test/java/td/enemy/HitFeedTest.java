package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class HitFeedTest {

    private static final AttackProfile HIT = AttackProfile.none();
    private static final AttackProfile PERIODIC = AttackProfile.none().asPeriodic();

    private static GameWorld newWorld() {
        return WorldFixtures.newWorldOnBoard(1, 1001, 1001);
    }

    private static Damage physicalPoints(float points) {
        return Damage.physical(DamageUnits.ofPoints(points));
    }

    @Test
    void anUnwatchedFeedKeepsNothingOfAHit() {
        GameWorld world = newWorld();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 100, 1);
        mob.takeHit(physicalPoints(10), HIT);

        world.hitFeed().watch();

        assertThat(world.hitFeed().drain().isNone()).isTrue();
    }

    @Test
    void aWatchedHitIsHandedOverWithItsTargetAndWhatItWasWorth() {
        GameWorld world = newWorld();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 100, 1);
        world.hitFeed().watch();

        mob.takeHit(physicalPoints(30), HIT);

        LandedDamage landed = world.hitFeed().drain();
        assertThat(landed.hits()).hasSize(1);
        assertThat(landed.hits().getFirst().target()).isSameAs(mob);
        assertThat(landed.hits().getFirst().result().worth()).isEqualTo(DamageUnits.ofPoints(30));
    }

    @Test
    void aHitsWorthCountsWhatWentPastTheHealthThatWasLeft() {
        GameWorld world = newWorld();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 100, 1);
        world.hitFeed().watch();

        mob.takeHit(physicalPoints(150), HIT);

        HitResult result = world.hitFeed().drain().hits().getFirst().result();
        assertThat(result.worth()).isEqualTo(DamageUnits.ofPoints(150));
        assertThat(result.landed().amount()).isEqualTo(DamageUnits.ofPoints(100));
    }

    @Test
    void aShieldsShareIsHandedOverApartFromTheWorth() {
        GameWorld world = newWorld();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 1000, 1);
        mob.applyEffect(Effect.shield(DamageUnits.ofPoints(300), 100, DamageSink.none()));
        world.hitFeed().watch();

        mob.takeHit(physicalPoints(400), HIT);

        HitResult result = world.hitFeed().drain().hits().getFirst().result();
        assertThat(result.absorbed()).isEqualTo(DamageUnits.ofPoints(300));
        assertThat(result.worth()).isEqualTo(DamageUnits.ofPoints(100));
    }

    @Test
    void theHitThatKillsSaysSo() {
        GameWorld world = newWorld();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 100, 1);
        world.hitFeed().watch();

        mob.takeHit(physicalPoints(60), HIT);
        mob.takeHit(physicalPoints(60), HIT);

        LandedDamage landed = world.hitFeed().drain();
        assertThat(landed.hits()).extracting(LandedHit::killed).containsExactly(false, true);
    }

    @Test
    void periodicDamageIsSummedPerEnemyAndTypeBetweenDrains() {
        GameWorld world = newWorld();
        DefinedEnemyMob first = EnemyFixtures.plainMob(world, 1000, 1);
        DefinedEnemyMob second = EnemyFixtures.plainMob(world, 1000, 1);
        world.hitFeed().watch();

        for (int tick = 0; tick < 3; tick++) {
            first.takeHit(Damage.physical(250), PERIODIC);
            first.takeHit(Damage.magic(100), PERIODIC);
            second.takeHit(Damage.magic(40), PERIODIC);
        }

        LandedDamage landed = world.hitFeed().drain();
        assertThat(landed.hits()).isEmpty();
        assertThat(landed.periodic()).containsExactly(
                new PeriodicLanding(first, 750, 300, false),
                new PeriodicLanding(second, 0, 120, false));
    }

    @Test
    void drainingEmptiesTheFeed() {
        GameWorld world = newWorld();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 100, 1);
        world.hitFeed().watch();
        mob.takeHit(physicalPoints(10), HIT);
        mob.takeHit(Damage.magic(100), PERIODIC);

        world.hitFeed().drain();

        assertThat(world.hitFeed().drain().isNone()).isTrue();
    }

    @Test
    void aFullFeedDropsFurtherHitsAndCountsThem() {
        GameWorld world = newWorld();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 1_000_000, 1);
        world.hitFeed().watch();

        for (int hit = 0; hit < HitFeed.MOST_HITS + 3; hit++) {
            mob.takeHit(Damage.physical(1), HIT);
        }

        LandedDamage landed = world.hitFeed().drain();
        assertThat(landed.hits()).hasSize(HitFeed.MOST_HITS);
        assertThat(landed.missed()).isEqualTo(3);
    }

    @Test
    void clearingKeepsItWatchedAndStartsANewGeneration() {
        GameWorld world = newWorld();
        DefinedEnemyMob mob = EnemyFixtures.plainMob(world, 100, 1);
        world.hitFeed().watch();
        mob.takeHit(physicalPoints(10), HIT);
        int before = world.hitFeed().generation();

        world.hitFeed().clear();

        boolean clearedEmpty = world.hitFeed().drain().isNone();
        mob.takeHit(physicalPoints(10), HIT);

        assertThat(clearedEmpty).isTrue();
        assertThat(world.hitFeed().drain().isNone()).isFalse();
        assertThat(world.hitFeed().generation()).isEqualTo(before + 1);
    }
}
