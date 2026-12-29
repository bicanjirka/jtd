package td.enemy;

import org.junit.jupiter.api.Test;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.world.GameWorld;
import td.zone.ZoneKind;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class WetEnemyTest {

    private static final int WET_TICKS = 30;
    private static final int FREEZE_TICKS = 20;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private DefinedEnemyMob mob(Trait... traits) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("soaked").withTraits(List.of(traits)));
    }

    private static int frozenFor(DefinedEnemyMob mob) {
        return mob.activeEffects().stream().filter(effect -> effect.kind() == EffectKind.FREEZE).findFirst().orElseThrow()
                .remainingTicks();
    }

    @Test
    void aFreezeOnAWetEnemyLastsTwiceAsLong() {
        DefinedEnemyMob dry = this.mob();
        DefinedEnemyMob wet = this.mob();
        wet.applyEffect(Effect.wet(WET_TICKS, DamageSink.none()));

        dry.applyEffect(Effect.freeze(FREEZE_TICKS, DamageSink.none()));
        wet.applyEffect(Effect.freeze(FREEZE_TICKS, DamageSink.none()));

        assertThat(frozenFor(wet)).isEqualTo(2 * frozenFor(dry));
    }

    @Test
    void noHealTakesOnAWetEnemy() {
        DefinedEnemyMob wet = this.mob();
        wet.applyEffect(Effect.wet(WET_TICKS, DamageSink.none()));

        wet.applyEffect(Effect.heal(1, FREEZE_TICKS, DamageSink.none()));

        assertThat(wet.hasEffect(EffectKind.HEAL)).isFalse();
    }

    @Test
    void everyGroundReachesAnAirborneEnemyWhileItIsWetAndNoLonger() {
        DefinedEnemyMob flier = this.mob(GroundTrait.airborne());
        List<ZoneKind> floatedOver = Stream.of(ZoneKind.values()).filter(kind -> !flier.standsOn(kind)).toList();

        flier.applyEffect(Effect.wet(WET_TICKS, DamageSink.none()));
        List<ZoneKind> overWhileWet = Stream.of(ZoneKind.values()).filter(kind -> !flier.heldBy(kind)).toList();
        EnemyFixtures.tickEnemies(this.world, 1, WET_TICKS + 1);

        assertThat(floatedOver).isNotEmpty();
        assertThat(overWhileWet).isEmpty();
        assertThat(floatedOver).noneMatch(flier::standsOn);
    }

    @Test
    void aWetEnemyGetsNothingFromItsHiveUntilItIsDry() {
        DefinedEnemyMob drone = this.mob(HivemindTrait.near(6f, 3));
        float alone = drone.stats().value(EnemyStat.ARMOR);
        this.mob();
        EnemyFixtures.tickEnemies(this.world, 1, 1);
        float beside = drone.stats().value(EnemyStat.ARMOR);

        drone.applyEffect(Effect.wet(WET_TICKS, DamageSink.none()));
        float whileWet = drone.stats().value(EnemyStat.ARMOR);
        EnemyFixtures.tickEnemies(this.world, 2, WET_TICKS + 2);

        assertThat(beside).isGreaterThan(alone);
        assertThat(whileWet).isEqualTo(alone);
        assertThat(drone.stats().value(EnemyStat.ARMOR)).isEqualTo(beside);
    }
}
