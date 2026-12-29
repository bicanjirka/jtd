package td.effect;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.stat.BaseStats;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.stat.StatSheet;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ActiveEffectsTest {

    private static float resolved(ActiveEffects effects, EnemyStat stat) {
        return new StatSheet(BaseStats.defaults(EnemyStat.class).with(EnemyStat.MOVE_SPEED, 1f), effects::contributeTo).value(stat);
    }

    private static DamageSink recordingSink(List<Damage> received) {
        return received::add;
    }

    @Test
    void aPoolReadsFullerTheLongerItWouldBurnAndFullOnceItWouldBurnLongEnough() {
        ActiveEffects small = new ActiveEffects();
        ActiveEffects large = new ActiveEffects();
        ActiveEffects huge = new ActiveEffects();

        small.apply(Effect.burn(Damage.magic(1_000), DamageSink.none()));
        large.apply(Effect.burn(Damage.magic(4_000), DamageSink.none()));
        huge.apply(Effect.burn(Damage.magic(10_000_000), DamageSink.none()));

        assertThat(large.fullness(EffectKind.BURN).orElseThrow())
                .isCloseTo(2 * small.fullness(EffectKind.BURN).orElseThrow(), within(1e-4));
        assertThat(huge.fullness(EffectKind.BURN).orElseThrow()).isEqualTo(1.0);
    }

    @Test
    void aRefreshedStackKeepsTheLongerClock() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.vulnerable(1, 100, DamageSink.none()));

        effects.apply(Effect.vulnerable(1, 40, DamageSink.none()));

        assertThat(effects.clockTicks(EffectKind.VULNERABLE).orElseThrow()).isGreaterThanOrEqualTo(100);
    }

    @Test
    void aStrongerIceLandingOnAHeldFreezeTurnsItToItsOwnAndEndsItWhenItWouldHaveEnded() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.freeze(30, IceKind.FROST, DamageSink.none()));

        effects.apply(Effect.freeze(100, IceKind.SHADE, DamageSink.none()));
        effects.apply(Effect.freeze(100, IceKind.FROST, DamageSink.none()));

        assertThat(effects.find(EffectKind.FREEZE).orElseThrow()).satisfies(freeze -> {
            assertThat(freeze.ice()).isEqualTo(IceKind.SHADE);
            assertThat(freeze.remainingTicks()).isEqualTo(30);
        });
    }

    @Test
    void rubyIsStrongerIceThanShadeAndShadeThanFrost() {
        assertThat(IceKind.SHADE.strongerOf(IceKind.RUBY)).isEqualTo(IceKind.RUBY);
        assertThat(IceKind.RUBY.strongerOf(IceKind.SHADE)).isEqualTo(IceKind.RUBY);
        assertThat(IceKind.FROST.strongerOf(IceKind.SHADE)).isEqualTo(IceKind.SHADE);
    }

    @Test
    void withNoActiveEffectsEveryStatKeepsItsBase() {
        BaseStats<EnemyStat> base = BaseStats.defaults(EnemyStat.class).with(EnemyStat.MOVE_SPEED, 1f);

        StatSheet sheet = new StatSheet(base, new ActiveEffects()::contributeTo);

        for (EnemyStat stat : EnemyStat.values()) {
            assertThat(sheet.value(stat)).as(stat.name()).isEqualTo(base.value(stat));
        }
    }

    @Test
    void aSlowHoldsItsStrengthThenFadesOverTheEndOfItsTime() {
        ActiveEffects effects = new ActiveEffects();
        int duration = 2 * ActiveEffects.SLOW_FADE_TICKS;
        effects.apply(Effect.chill(0.4f, duration, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(0.6f, within(0.001f));

        tickTimes(effects, ActiveEffects.SLOW_FADE_TICKS);
        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(0.6f, within(0.001f));

        tickTimes(effects, ActiveEffects.SLOW_FADE_TICKS / 2);
        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(0.8f, within(0.001f));
        assertThat(effects.activeKinds()).containsExactly(EffectKind.CHILL);

        tickTimes(effects, ActiveEffects.SLOW_FADE_TICKS - ActiveEffects.SLOW_FADE_TICKS / 2);
        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isEqualTo(1f);
        assertThat(effects.activeKinds()).isEmpty();
    }

    @Test
    void aSlowShorterThanTheFadeFadesOverItsWholeLength() {
        ActiveEffects effects = new ActiveEffects();
        int duration = ActiveEffects.SLOW_FADE_TICKS / 2;
        effects.apply(Effect.chill(0.4f, duration, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(0.6f, within(0.001f));

        tickTimes(effects, 1);

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED))
                .isCloseTo(1f - 0.4f * (duration - 1) / duration, within(0.001f));
    }

    @Test
    void aGrowingSlowGrowsByTheTickItHasRunFromItsStart() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.blight(100, 0.01f, 0.05f, 0f, DamageSink.none()));

        for (int i = 0; i < 10; i++) {
            effects.tick();
        }

        assertThat(effects.slowNow(EffectKind.BLIGHT)).isCloseTo(0.05f + 10 * 0.01f, within(0.001f));
    }

    @Test
    void aGrowingSlowNeverTakesLessThanItsFloor() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.blight(100, 0.01f, 0f, 0.3f, DamageSink.none()));

        effects.tick();

        assertThat(effects.slowNow(EffectKind.BLIGHT)).isCloseTo(0.3f, within(0.001f));
    }

    @Test
    void aGrowingSlowAppliedAgainKeepsWhatItHadGrownToWhileItStartsOver() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.blight(100, 0.01f, 0f, 0f, DamageSink.none()));
        for (int i = 0; i < 30; i++) {
            effects.tick();
        }

        float grown = effects.find(EffectKind.BLIGHT).orElseThrow().grownSlow();
        effects.apply(Effect.blight(100, 0.01f, 0f, grown, DamageSink.none()));

        assertThat(effects.slowNow(EffectKind.BLIGHT)).isCloseTo(0.3f, within(0.001f));
        for (int i = 0; i < 40; i++) {
            effects.tick();
        }
        assertThat(effects.slowNow(EffectKind.BLIGHT)).isCloseTo(0.4f, within(0.001f));
    }

    @Test
    void aRefreshedSlowStaysFull() {
        ActiveEffects effects = new ActiveEffects();
        for (int i = 0; i < 3 * ActiveEffects.SLOW_FADE_TICKS; i++) {
            effects.apply(Effect.tarred(0.4f, ActiveEffects.SLOW_FADE_TICKS, DamageSink.none()));

            assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(1f - 0.4f, within(0.001f));

            effects.tick();
        }
    }

    @Test
    void aWeakerSlowOfOneKindIsIgnoredWhileTheStrongerRunsAndNeverStretchesIt() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.chill(0.6f, 20, DamageSink.none()));

        effects.apply(Effect.chill(0.1f, 160, DamageSink.none()));

        assertThat(effects.find(EffectKind.CHILL).orElseThrow().slowStrength()).isEqualTo(0.6f);
        assertThat(effects.remainingTicks(EffectKind.CHILL)).hasValue(20);
    }

    @Test
    void aStrongerSlowOfOneKindReplacesTheWeakerTailAndAll() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.chill(0.1f, 160, DamageSink.none()));

        effects.apply(Effect.chill(0.6f, 20, DamageSink.none()));

        assertThat(effects.find(EffectKind.CHILL).orElseThrow().slowStrength()).isEqualTo(0.6f);
        assertThat(effects.remainingTicks(EffectKind.CHILL)).hasValue(20);
    }

    @Test
    void ofTwoEqualSlowsOfOneKindTheLongerHolds() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.chill(0.3f, 40, DamageSink.none()));

        effects.apply(Effect.chill(0.3f, 10, DamageSink.none()));
        assertThat(effects.remainingTicks(EffectKind.CHILL)).hasValue(40);

        effects.apply(Effect.chill(0.3f, 80, DamageSink.none()));
        assertThat(effects.remainingTicks(EffectKind.CHILL)).hasValue(80);
    }

    @Test
    void ofSlowsOfDifferentKindsOnlyTheStrongestApplies() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.chill(0.7f, 100, DamageSink.none()));
        effects.apply(Effect.tarred(0.4f, 100, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(0.3f, within(0.001f));
    }

    @Test
    void aSlowTakesItsShareOfASpeedGain() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.hastened(100, DamageSink.none()));
        float hastened = resolved(effects, EnemyStat.MOVE_SPEED);

        effects.apply(Effect.chill(0.25f, 100, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(hastened * 0.75f, within(0.001f));
    }

    @Test
    void anAnchorHoldsAGainToItsCeilingOnBase() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.hastened(100, DamageSink.none()));

        effects.apply(Effect.anchored(100, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED))
                .isCloseTo(1f - EffectKind.ANCHORED.rule().slowPerStack(), within(0.001f));
    }

    @Test
    void aSlowWeakerThanAnAnchorAddsNothingToIt() {
        float ceiling = 1f - EffectKind.ANCHORED.rule().slowPerStack();
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.anchored(100, DamageSink.none()));

        effects.apply(Effect.chill((1f - ceiling) / 2f, 100, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(ceiling, within(0.001f));
    }

    @Test
    void aSlowStrongerThanAnAnchorGoesBelowIt() {
        float ceiling = 1f - EffectKind.ANCHORED.rule().slowPerStack();
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.anchored(100, DamageSink.none()));

        effects.apply(Effect.chill(1f - ceiling / 2f, 100, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(ceiling / 2f, within(0.001f));
    }

    @Test
    void anAnchorFadesOverTheEndOfItsTime() {
        float slow = EffectKind.ANCHORED.rule().slowPerStack();
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.anchored(2 * ActiveEffects.SLOW_FADE_TICKS, DamageSink.none()));

        tickTimes(effects, ActiveEffects.SLOW_FADE_TICKS + ActiveEffects.SLOW_FADE_TICKS / 2);

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(1f - slow / 2f, within(0.001f));
    }

    @Test
    void amberMakesASlowStrongerForAsLongAsBothLastAndNeverAStop() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.chill(0.5f, 100, DamageSink.none()));
        float chilled = resolved(effects, EnemyStat.MOVE_SPEED);

        effects.apply(Effect.ambered(DamageSink.none()));
        float ambered = resolved(effects, EnemyStat.MOVE_SPEED);
        effects.apply(Effect.chill(0.99f, 100, DamageSink.none()));
        float nearlyHeld = resolved(effects, EnemyStat.MOVE_SPEED);

        assertThat(ambered).isLessThan(chilled);
        assertThat(nearlyHeld).isPositive().isLessThan(ambered);
    }

    @Test
    void aDragTakesTheShareOfSpeedItWasGiven() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.dragged(0.2f, 100, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(1f - 0.2f, within(0.001f));
    }

    private static void tickTimes(ActiveEffects effects, int times) {
        for (int i = 0; i < times; i++) {
            effects.tick();
        }
    }

    @Test
    void aFreezeZeroesTheSpeedMultiplier() {
        ActiveEffects effects = new ActiveEffects();

        effects.apply(Effect.freeze(3, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isZero();
    }

    @Test
    void aFreezeStillZeroesTheSpeedOfAChilledEnemyItDoesNotConsume() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.freeze(3, DamageSink.none()));

        effects.apply(Effect.chill(0.5f, 3, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isZero();
    }

    @Test
    void aPoolDealsWhatItHasBurnedInAPulseOnItsFirstTickAndEveryFifthAfter() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> received = new ArrayList<>();
        int fuel = 10_000;
        effects.apply(Effect.burn(Damage.magic(fuel), recordingSink(received)));

        effects.tick();
        tickTimes(effects, 4);
        assertThat(received).containsExactly(Damage.magic(Math.round(burnedIn(fuel, 1))));

        effects.tick();
        assertThat(received).hasSize(2);
        assertThat(received.get(1).amount()).isCloseTo(Math.round(burnedIn(fuel, 6) - burnedIn(fuel, 1)), within(1));
    }

    /**
     * What a pool of {@code fuel} damage units has burned after {@code ticks}: each tick burns the same multiple of
     * the root of what is left, the one whose pool would empty in its burn time.
     */
    private static float burnedIn(float fuel, int ticks) {
        double rate = 2 * Math.sqrt(fuel) / PoolBurner.burnTicksOf(fuel);
        double left = fuel;
        for (int t = 0; t < ticks; t++) {
            left -= Math.min(left, rate * Math.sqrt(left));
        }
        return (float) (fuel - left);
    }

    @Test
    void aPoolDealsExactlyItsFuelAndEnds() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> received = new ArrayList<>();
        effects.apply(Effect.burn(Damage.magic(12_345), recordingSink(received)));

        tickTimes(effects, 600);

        assertThat(received.stream().mapToInt(Damage::amount).sum()).isCloseTo(12_345, within(1));
        assertThat(effects.has(EffectKind.BURN)).isFalse();
    }

    @Test
    void fourTimesTheFuelBurnsForTwiceAsLong() {
        int small = ticksToBurnOut(10_000);
        int large = ticksToBurnOut(40_000);

        assertThat((float) large / small).isCloseTo(2f, within(0.1f));
    }

    private static int ticksToBurnOut(int fuel) {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.burn(Damage.magic(fuel), DamageSink.none()));
        int ticks = 0;
        while (effects.has(EffectKind.BURN)) {
            effects.tick();
            ticks++;
        }
        return ticks;
    }

    @Test
    void aPoolOfLessThanAUnitBurnsAtOnce() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> received = new ArrayList<>();
        effects.apply(Effect.burn(Damage.magic(1), recordingSink(received)));

        effects.tick();

        assertThat(effects.activeKinds()).doesNotContain(EffectKind.BURN);
        assertThat(received).containsExactly(Damage.magic(1));
    }

    @Test
    void fuelAddsInFullWithNoCap() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.burn(Damage.magic(1_000), DamageSink.none()));

        for (int i = 0; i < 20; i++) {
            effects.apply(Effect.burn(Damage.magic(1_000), DamageSink.none()));
        }

        assertThat(fuelOf(effects, EffectKind.BURN)).isEqualTo(21_000f);
    }

    @Test
    void fuelFromASourceAlreadyFeedingAPoolJoinsItsShare() {
        ActiveEffects effects = new ActiveEffects();
        AttackOrigin tower = AttackOrigin.fresh();
        effects.apply(Effect.burn(Damage.magic(1_000), DamageSink.none()).from(tower));

        effects.apply(Effect.burn(Damage.magic(500), DamageSink.none()).from(tower));
        effects.apply(Effect.burn(Damage.magic(500), DamageSink.none()).from(AttackOrigin.fresh()));

        assertThat(effects.find(EffectKind.BURN).orElseThrow().fuel()).extracting(FuelContribution::fuel)
                .containsExactly(1_500f, 500f);
    }

    @Test
    void aSecondTowersFuelIsCreditedToThatTowerRatherThanToTheTowerThatStartedTheBurn() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> firstTower = new ArrayList<>();
        List<Damage> secondTower = new ArrayList<>();
        effects.apply(Effect.burn(Damage.magic(4_000), recordingSink(firstTower)));
        tickTimes(effects, 5);

        effects.apply(Effect.burn(Damage.magic(6_000), recordingSink(secondTower)));
        tickTimes(effects, 600);

        assertThat(total(secondTower)).isCloseTo(6_000, within(1));
        assertThat(total(firstTower) + total(secondTower)).isCloseTo(10_000, within(1));
    }

    private static int total(List<Damage> received) {
        return received.stream().mapToInt(Damage::amount).sum();
    }

    @Test
    void threeTowersFeedingOneBurnAreEachCreditedTheirOwnShareOfEveryPulse() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> firstTower = new ArrayList<>();
        List<Damage> secondTower = new ArrayList<>();
        List<Damage> thirdTower = new ArrayList<>();
        effects.apply(Effect.burn(Damage.magic(6_000), recordingSink(firstTower)));
        effects.apply(Effect.burn(Damage.magic(3_000), recordingSink(secondTower)));
        effects.apply(Effect.burn(Damage.magic(1_000), recordingSink(thirdTower)));

        effects.tick();

        int pulse = Math.round(burnedIn(10_000, 1));
        assertThat(total(firstTower)).isCloseTo(Math.round(pulse * 0.6f), within(1));
        assertThat(total(secondTower)).isCloseTo(Math.round(pulse * 0.3f), within(1));
        assertThat(total(firstTower) + total(secondTower) + total(thirdTower)).isEqualTo(pulse);
    }

    @Test
    void chillAndBurnAreTrackedIndependentlyBySeparateKinds() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> received = new ArrayList<>();
        effects.apply(Effect.chill(0.5f, 5, DamageSink.none()));
        effects.apply(Effect.burn(Damage.magic(10), recordingSink(received)));

        effects.tick();

        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isCloseTo(0.6f, within(0.001f));
        assertThat(received).hasSize(1);
    }

    @Test
    void aShieldAbsorbsUntilItsPoolRunsOut() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(500f, 100, DamageSink.none()));

        int first = effects.absorb(DamageType.PHYSICAL, 300, 1f);
        int second = effects.absorb(DamageType.PHYSICAL, 300, 1f);

        assertThat(first).isEqualTo(300);
        assertThat(second).isEqualTo(200);
        assertThat(effects.has(EffectKind.SHIELD)).isFalse();
        assertThat(resolved(effects, EnemyStat.PHYSICAL_DAMAGE_TAKEN)).isEqualTo(1f);
    }

    @Test
    void aShieldAbsorbsNothingOnceItExpires() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(500f, 1, DamageSink.none()));

        effects.tick();

        assertThat(effects.absorb(DamageType.PHYSICAL, 300, 1f)).isZero();
    }

    @Test
    void aLastingShieldOutlivesAnyClockShowsNoTimeLeftAndEndsOnlyWhenBroken() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(500f, Effect.LASTING_TICKS, DamageSink.none()));

        for (int tick = 0; tick < 10_000; tick++) {
            effects.tick();
        }

        assertThat(effects.remainingTicks(EffectKind.SHIELD)).isEmpty();
        assertThat(effects.absorb(DamageType.PHYSICAL, 300, 1f)).isEqualTo(300);
        assertThat(effects.absorb(DamageType.PHYSICAL, 300, 1f)).isEqualTo(200);
        assertThat(effects.has(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void anInvisibilityEffectSetsFullStealthForItsDuration() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.invisible(1, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.STEALTH)).isEqualTo(1f);

        effects.tick();

        assertThat(resolved(effects, EnemyStat.STEALTH)).isZero();
    }

    @Test
    void aReappliedShieldKeepsTheLargerPoolAndTheLongerTime() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(600f, 5, DamageSink.none()));

        effects.apply(Effect.shield(200f, 10, DamageSink.none()));

        assertThat(effects.shieldGauge()).isEqualTo(new ShieldGauge(6f, 6f));
        assertThat(effects.remainingTicks(EffectKind.SHIELD)).hasValue(10);
    }

    @Test
    void aShieldSaysItKeepsOutOneTypeOnlyWhileEveryShareOfItDoes() {
        ActiveEffects physical = new ActiveEffects();
        physical.apply(Effect.shield(300f, 50, DamageSink.none()).withShieldRestrictedTo(DamageType.PHYSICAL));
        ActiveEffects mixed = new ActiveEffects();
        mixed.apply(Effect.shield(300f, 50, DamageSink.none()).withShieldRestrictedTo(DamageType.PHYSICAL)
                .from(AttackOrigin.fresh()));
        mixed.apply(Effect.shield(300f, 50, DamageSink.none()).from(AttackOrigin.fresh()));

        Optional<DamageType> one = physical.shieldGauge().only();
        Optional<DamageType> both = mixed.shieldGauge().only();

        assertThat(one).contains(DamageType.PHYSICAL);
        assertThat(both).isEmpty();
    }

    @Test
    void shieldsFromTwoSourcesStackAndTheOneEndingSoonestTakesAHitFirst() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(300f, 50, DamageSink.none()).from(AttackOrigin.fresh()));
        effects.apply(Effect.shield(300f, 5, DamageSink.none()).from(AttackOrigin.fresh()));
        float together = effects.shieldGauge().remaining();

        effects.absorb(DamageType.PHYSICAL, 200, 1f);
        tickTimes(effects, 5);

        assertThat(together).isEqualTo(DamageUnits.inPoints(600));
        assertThat(effects.shieldGauge().remaining()).isEqualTo(DamageUnits.inPoints(300));
    }

    @Test
    void aShieldWorthMoreHoldsThatManyTimesItsPointsOfAHit() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(100f, 50, DamageSink.none()));

        int held = effects.absorb(DamageType.PHYSICAL, 500, 2f);

        assertThat(held).isEqualTo(200);
        assertThat(effects.has(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void aShieldWorthNothingBreaksOnTheFirstHitItMeetsAndHoldsNothing() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(400f, 50, DamageSink.none()).withShieldRestrictedTo(DamageType.PHYSICAL));

        int magic = effects.absorb(DamageType.MAGIC, 100, 0f);
        boolean standsAfterMagic = effects.has(EffectKind.SHIELD);
        int physical = effects.absorb(DamageType.PHYSICAL, 100, 0f);

        assertThat(magic).isZero();
        assertThat(standsAfterMagic).isTrue();
        assertThat(physical).isZero();
        assertThat(effects.has(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void onceAShieldThatLastsUntilBrokenBreaksTheTimedOnesLeftShowTheirTime() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(100f, Effect.LASTING_TICKS, DamageSink.none()).withShieldRestrictedTo(DamageType.MAGIC)
                .from(AttackOrigin.fresh()));
        effects.apply(Effect.shield(300f, 40, DamageSink.none()).withShieldRestrictedTo(DamageType.PHYSICAL)
                .from(AttackOrigin.fresh()));
        boolean timeShownWhileLasting = effects.remainingTicks(EffectKind.SHIELD).isPresent();

        effects.absorb(DamageType.MAGIC, 100, 1f);

        assertThat(timeShownWhileLasting).isFalse();
        assertThat(effects.remainingTicks(EffectKind.SHIELD)).hasValue(40);
    }

    @Test
    void aPhysicalShieldLetsMagicThrough() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(400f, 5, DamageSink.none()).withShieldRestrictedTo(DamageType.PHYSICAL));

        assertThat(effects.absorb(DamageType.MAGIC, 100, 1f)).isZero();
        assertThat(effects.absorb(DamageType.PHYSICAL, 100, 1f)).isEqualTo(100);
    }

    @Test
    void anUnrestrictedShieldStillAbsorbsBothDamageKinds() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(400f, 5, DamageSink.none()));

        assertThat(effects.absorb(DamageType.MAGIC, 100, 1f)).isEqualTo(100);
        assertThat(effects.absorb(DamageType.PHYSICAL, 100, 1f)).isEqualTo(100);
    }

    @Test
    void weakeningAShieldTakesItsShareOfWhatRemains() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(400f, 100, DamageSink.none()));
        effects.absorb(DamageType.PHYSICAL, 200, 1f);

        effects.weakenShield(0.25f);

        assertThat(effects.shieldGauge().remaining()).isEqualTo(1.5f);
    }

    @Test
    void aDoseDealsHalfAsMuchOverEachHalfLifeAsOverTheOneBeforeAndIsSpentOnceUnderItsFloor() {
        int halfLife = 40;
        float pointsPerSecond = 8f;
        ActiveEffects effects = new ActiveEffects();
        List<Damage> first = new ArrayList<>();
        Effect dose = Effect.irradiated(pointsPerSecond, halfLife, recordingSink(first));
        effects.apply(dose);

        tickTimes(effects, halfLife);
        int dealtFirst = first.stream().mapToInt(Damage::amount).sum();
        first.clear();
        tickTimes(effects, halfLife);
        int dealtSecond = first.stream().mapToInt(Damage::amount).sum();

        double halvings = Math.log(DamageUnits.ofPoints(pointsPerSecond) / TickRate.TICKS_PER_SECOND
                / EffectDynamics.Dose.SPENT_PER_TICK) / Math.log(2);
        assertThat(dose.remainingTicks()).isEqualTo((int) Math.ceil(halvings * halfLife));
        assertThat(first).allMatch(hit -> hit.type() == DamageType.PHYSICAL && hit.measure() == Damage.Measure.TRUE);
        assertThat(dealtFirst).isPositive();
        assertThat((float) dealtSecond).isCloseTo(dealtFirst / 2f, within(2f));
        tickTimes(effects, dose.remainingTicks());
        assertThat(effects.has(EffectKind.IRRADIATED)).isFalse();
    }

    @Test
    void aSecondDoseAddsItsRateToWhatIsLeftOfTheFirst() {
        ActiveEffects apart = new ActiveEffects();
        ActiveEffects together = new ActiveEffects();
        List<Damage> fromApart = new ArrayList<>();
        List<Damage> fromTogether = new ArrayList<>();

        apart.apply(Effect.irradiated(8f, 40, recordingSink(fromApart)));
        apart.apply(Effect.irradiated(8f, 40, recordingSink(fromApart)));
        together.apply(Effect.irradiated(16f, 40, recordingSink(fromTogether)));
        tickTimes(apart, 400);
        tickTimes(together, 400);

        assertThat(fromApart.stream().mapToInt(Damage::amount).sum())
                .isEqualTo(fromTogether.stream().mapToInt(Damage::amount).sum()).isPositive();
    }

    @ParameterizedTest
    @CsvSource({"300", "-20", "-200"})
    void aDoseHoldsRegenerationHealsIncludedToNoMoreThanZero(float regeneration) {
        int heal = 50;
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.irradiated(8f, 40, DamageSink.none()));
        effects.apply(Effect.heal(heal, 100, DamageSink.none()));

        float resolved = new StatSheet(BaseStats.defaults(EnemyStat.class).with(EnemyStat.REGENERATION, regeneration),
                effects::contributeTo).value(EnemyStat.REGENERATION);

        assertThat(resolved).isEqualTo(Math.min(0f, regeneration + heal));
    }

    @Test
    void aHealEffectRestoresItsPerTickAmountForItsDuration() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.heal(50, 2, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.REGENERATION)).isEqualTo(50f);

        effects.tick();
        assertThat(resolved(effects, EnemyStat.REGENERATION)).isEqualTo(50f);

        effects.tick();
        assertThat(resolved(effects, EnemyStat.REGENERATION)).isZero();
    }

    @Test
    void aRecastFromTheSameSourceKeepsTheLargerHealAndTheLaterEnd() {
        ActiveEffects effects = new ActiveEffects();
        AttackOrigin source = AttackOrigin.fresh();
        effects.apply(Effect.heal(80, 5, DamageSink.none()).from(source));

        effects.apply(Effect.heal(20, 10, DamageSink.none()).from(source));

        assertThat(resolved(effects, EnemyStat.REGENERATION)).isEqualTo(80f);
        assertThat(effects.remainingTicks(EffectKind.HEAL)).hasValue(10);
    }

    @Test
    void healsFromTwoSourcesAddUpAndEachEndsOnItsOwnClock() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.heal(80, 2, DamageSink.none()).from(AttackOrigin.fresh()));
        effects.apply(Effect.heal(20, 4, DamageSink.none()).from(AttackOrigin.fresh()));
        float together = resolved(effects, EnemyStat.REGENERATION);

        tickTimes(effects, 2);

        assertThat(together).isEqualTo(100f);
        assertThat(resolved(effects, EnemyStat.REGENERATION)).isEqualTo(20f);
        assertThat(effects.remainingTicks(EffectKind.HEAL)).hasValue(2);
    }

    @Test
    void sharesFromDifferentSourcesAddUpToTheCapAndARecastRefreshesItsOwn() {
        ActiveEffects effects = new ActiveEffects();
        int cap = EffectKind.VULNERABLE.maxStacks();
        AttackOrigin first = AttackOrigin.fresh();
        for (int source = 0; source <= cap; source++) {
            effects.apply(Effect.vulnerable(1, 80, DamageSink.none()).from(source == 0 ? first : AttackOrigin.fresh()));
        }

        effects.apply(Effect.vulnerable(1, 80, DamageSink.none()).from(first));

        assertThat(effects.stacks(EffectKind.VULNERABLE)).isEqualTo(cap);
        assertThat(effects.sources(EffectKind.VULNERABLE)).isEqualTo(cap + 1);
    }

    @Test
    void sharesEndOneSourceAtATimeEachOnItsOwnClock() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.vulnerable(1, 5, DamageSink.none()).from(AttackOrigin.fresh()));
        effects.apply(Effect.vulnerable(1, 10, DamageSink.none()).from(AttackOrigin.fresh()));

        tickTimes(effects, 5);
        int afterTheShorter = effects.stacks(EffectKind.VULNERABLE);
        tickTimes(effects, 5);

        assertThat(afterTheShorter).isEqualTo(1);
        assertThat(effects.stacks(EffectKind.VULNERABLE)).isZero();
        assertThat(resolved(effects, EnemyStat.PHYSICAL_DAMAGE_TAKEN)).isEqualTo(1f);
    }

    @Test
    void theInspectorReadsTheFirstShareToEnd() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.cracked(1, 30, DamageSink.none()).from(AttackOrigin.fresh()));
        effects.apply(Effect.cracked(2, 10, DamageSink.none()).from(AttackOrigin.fresh()));

        assertThat(effects.stacks(EffectKind.CRACKED)).isEqualTo(3);
        assertThat(effects.remainingTicks(EffectKind.CRACKED)).hasValue(10);
    }

    @Test
    void aRevealBeatsInvisibilityInTheStealthStat() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.invisible(100, DamageSink.none()));
        assertThat(resolved(effects, EnemyStat.STEALTH)).isEqualTo(1f);

        effects.apply(Effect.revealed(40, DamageSink.none()));

        assertThat(resolved(effects, EnemyStat.STEALTH)).isZero();
    }

    @Test
    void invisibilityShowsAgainOnceTheRevealRunsOut() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.invisible(100, DamageSink.none()));
        effects.apply(Effect.revealed(3, DamageSink.none()));

        tickTimes(effects, 3);

        assertThat(resolved(effects, EnemyStat.STEALTH)).isEqualTo(1f);
    }

    @Test
    void eachScorchedStackLowersResilienceByOneAndNoneWearOffWhileBurningKeepsEarningThem() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.burn(Damage.magic(fuelBurningFor(2_200)), DamageSink.none()));
        assertThat(resolved(effects, EnemyStat.RESILIENCE)).isEqualTo(-1f);

        tickTimes(effects, 100); // earned 1 + 10, decayed none
        assertThat(effects.stacks(EffectKind.SCORCHED)).isEqualTo(11);
        assertThat(resolved(effects, EnemyStat.RESILIENCE)).isEqualTo(-11f);

        tickTimes(effects, 2000);
        assertThat(effects.stacks(EffectKind.SCORCHED)).isEqualTo(EffectKind.SCORCHED.maxStacks());
    }

    @Test
    void reapplyingABurnFeedsItsPoolButAddsNoStacks() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.burn(Damage.magic(fuelBurningFor(60)), DamageSink.none()));
        tickTimes(effects, 25); // stacks: 1, then one every 10 ticks
        int before = effects.stacks(EffectKind.BURN);

        effects.apply(Effect.burn(Damage.magic(10), DamageSink.none()));

        assertThat(effects.stacks(EffectKind.BURN)).isEqualTo(before);
    }

    @Test
    void aBurnAndAPoisonPoolStackAsSeparatePoolsEachCreditingItsOwnTower() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> burnTower = new ArrayList<>();
        List<Damage> poisonTower = new ArrayList<>();
        effects.apply(Effect.burn(Damage.magic(10_000), recordingSink(burnTower)));
        effects.apply(Effect.poison(Damage.magic(4_000), recordingSink(poisonTower)));

        effects.tick();

        assertThat(burnTower).containsExactly(Damage.magic(Math.round(burnedIn(10_000, 1))));
        assertThat(poisonTower).containsExactly(Damage.magic(Math.round(burnedIn(4_000, 1))));
        assertThat(effects.activeKinds()).contains(EffectKind.BURN, EffectKind.POISON);
    }

    @Test
    void anEnemyCanBurnAgainOnceItsFreezeHasEnded() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.freeze(2, DamageSink.none()));
        tickTimes(effects, 2);

        effects.apply(Effect.burn(Damage.magic(10), DamageSink.none()));

        assertThat(effects.activeKinds()).containsExactlyInAnyOrder(EffectKind.BURN, EffectKind.SCORCHED);
        assertThat(effects.blockedKinds()).isEmpty();
    }

    @Test
    void aFreezeOnAnUnchilledEnemyIsNotExtended() {
        ActiveEffects effects = new ActiveEffects();

        effects.apply(Effect.freeze(20, DamageSink.none()));

        assertThat(effects.remainingTicks(EffectKind.FREEZE)).hasValue(20);
    }

    @Test
    void scorchedStacksOutlastTheBurnAndThenWearOffOneAtATime() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.burn(Damage.magic(fuelBurningFor(30)), DamageSink.none()));
        tickTimes(effects, 40);

        assertThat(effects.activeKinds()).containsExactly(EffectKind.SCORCHED);
        int lingering = effects.stacks(EffectKind.SCORCHED);
        assertThat(lingering).isGreaterThan(0);
        assertThat(resolved(effects, EnemyStat.RESILIENCE)).isEqualTo(-lingering);

        tickTimes(effects, 20);
        assertThat(effects.stacks(EffectKind.SCORCHED)).isEqualTo(lingering - 1);

        tickTimes(effects, 20 * lingering);
        assertThat(effects.activeKinds()).isEmpty();
        assertThat(resolved(effects, EnemyStat.RESILIENCE)).isZero();
    }

    @Test
    void aNewBurnEarnsItsFirstStackAtOnceOnTopOfTheOnesAlreadyEarned() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.burn(Damage.magic(fuelBurningFor(30)), DamageSink.none()));
        tickTimes(effects, 40);
        int earned = effects.stacks(EffectKind.SCORCHED);

        effects.apply(Effect.burn(Damage.magic(10), DamageSink.none()));

        assertThat(effects.stacks(EffectKind.SCORCHED)).isEqualTo(earned + 1);
    }

    @Test
    void sickenedStacksOutlastThePoisonAndItsSlowEndsWithThePool() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.poison(Damage.magic(fuelBurningFor(30)), DamageSink.none()));
        tickTimes(effects, 40);

        assertThat(effects.activeKinds()).containsExactly(EffectKind.SICKENED);
        assertThat(resolved(effects, EnemyStat.SPIRIT)).isEqualTo(-effects.stacks(EffectKind.SICKENED));
        assertThat(resolved(effects, EnemyStat.MOVE_SPEED)).isEqualTo(1f);
    }

    @Test
    void anApplicationHoldsItsCountThenItLosesAStackAWholeFadeStepAfter() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.scorched(5));

        tickTimes(effects, Effect.HOLD_TICKS + Effect.FADE_STEP_TICKS - 1);
        int before = effects.stacks(EffectKind.SCORCHED);
        effects.tick();

        assertThat(before).isEqualTo(5);
        assertThat(effects.stacks(EffectKind.SCORCHED)).isEqualTo(4);
    }

    @Test
    void aNewApplicationRestartsTheHoldAndAddsItsStacks() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.sundered(2));
        tickTimes(effects, Effect.HOLD_TICKS + Effect.FADE_STEP_TICKS);

        effects.apply(Effect.sundered(2));
        tickTimes(effects, Effect.HOLD_TICKS);

        assertThat(effects.stacks(EffectKind.SUNDERED)).isEqualTo(3);
        assertThat(effects.remainingTicks(EffectKind.SUNDERED)).hasValue(Effect.FADE_STEP_TICKS);
    }

    @Test
    void aCountNeverPassesItsKindsCap() {
        ActiveEffects effects = new ActiveEffects();
        int cap = EffectKind.SUNDERED.maxStacks();

        effects.apply(Effect.sundered(cap));
        effects.apply(Effect.sundered(cap));

        assertThat(effects.stacks(EffectKind.SUNDERED)).isEqualTo(cap);
    }

    @Test
    void aShorterFadeStepLosesStacksSooner() {
        ActiveEffects slow = new ActiveEffects();
        ActiveEffects quick = new ActiveEffects();
        slow.apply(Effect.sundered(4));
        quick.apply(Effect.sundered(4).retimedBy(0.5f));

        tickTimes(slow, Effect.HOLD_TICKS / 2 + 2 * (Effect.FADE_STEP_TICKS / 2));
        tickTimes(quick, Effect.HOLD_TICKS / 2 + 2 * (Effect.FADE_STEP_TICKS / 2));

        assertThat(slow.stacks(EffectKind.SUNDERED)).isEqualTo(4);
        assertThat(quick.stacks(EffectKind.SUNDERED)).isEqualTo(2);
    }

    @Test
    void aHolderRaisesTheCountToItsLevelWithoutAddingAndIsShownAsHeld() {
        ActiveEffects effects = new ActiveEffects();

        effects.apply(Effect.resolve(10, 40, DamageSink.none()));
        effects.apply(Effect.resolve(10, 40, DamageSink.none()));
        effects.apply(Effect.resolve(6, 40, DamageSink.none()));

        assertThat(effects.stacks(EffectKind.RESOLVE)).isEqualTo(10);
        assertThat(effects.isHeld(EffectKind.RESOLVE)).isTrue();
        assertThat(effects.remainingTicks(EffectKind.RESOLVE)).isEmpty();
    }

    /** Fuel, in damage units, that a pool burns through in about {@code ticks}. */
    private static int fuelBurningFor(int ticks) {
        float reference = 10_000f;
        double rootPerTick = Math.sqrt(reference) / PoolBurner.burnTicksOf(reference);
        return (int) Math.round(Math.pow(ticks * rootPerTick, 2));
    }

    private static float resolvedOn(BaseStats<EnemyStat> base, ActiveEffects effects, EnemyStat stat) {
        return new StatSheet(base, effects::contributeTo).value(stat);
    }


    private static float fuelOf(ActiveEffects effects, EffectKind pool) {
        return effects.effects().stream().filter(effect -> effect.kind() == pool).findFirst()
                .map(Effect::fuelLevel).orElse(0f);
    }

    @Test
    void anyFireShowsAnInvisibleEnemyForAsLongAsItBurns() {
        ActiveEffects burning = new ActiveEffects();
        burning.apply(Effect.invisible(1000, DamageSink.none()));
        burning.apply(Effect.burn(Damage.magic(1), DamageSink.none()));
        ActiveEffects soulburning = new ActiveEffects();
        soulburning.apply(Effect.invisible(1000, DamageSink.none()));
        soulburning.apply(Effect.soulfire(Damage.magic(1), DamageSink.none()));
        float whileBurning = resolved(burning, EnemyStat.STEALTH);
        float whileSoulburning = resolved(soulburning, EnemyStat.STEALTH);

        burning.consume(EffectKind.BURN);

        assertThat(whileBurning).isZero();
        assertThat(whileSoulburning).isZero();
        assertThat(resolved(burning, EnemyStat.STEALTH)).isEqualTo(1f);
    }

    @Test
    void aFreezeLeavesTheFiresPoisonAndChillOnTheEnemy() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> dealt = new ArrayList<>();
        effects.apply(Effect.burn(Damage.magic(100), dealt::add));
        effects.apply(Effect.soulfire(Damage.magic(100), DamageSink.none()));
        effects.apply(Effect.poison(Damage.magic(100), DamageSink.none()));
        effects.apply(Effect.chill(0.4f, 40, DamageSink.none()));

        effects.apply(Effect.freeze(20, DamageSink.none()));

        assertThat(effects.activeKinds()).contains(EffectKind.BURN, EffectKind.SOULFIRE, EffectKind.POISON, EffectKind.CHILL,
                EffectKind.FREEZE);
        assertThat(dealt).isEmpty();
    }

    @Test
    void aFireCatchesOnAFrozenEnemyAtItsAuthoredStrength() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.freeze(20, DamageSink.none()));

        effects.apply(Effect.burn(Damage.magic(100), DamageSink.none()));

        assertThat(effects.find(EffectKind.BURN).orElseThrow().fuelLevel()).isEqualTo(100f);
    }

    @Test
    void aRevealKeepsInvisibilityOutAndAnInvisibilityAlreadyThereWaitsItOut() {
        ActiveEffects revealedFirst = new ActiveEffects();
        revealedFirst.apply(Effect.revealed(10, DamageSink.none()));
        ActiveEffects cloakedFirst = new ActiveEffects();
        cloakedFirst.apply(Effect.invisible(20, DamageSink.none()));

        revealedFirst.apply(Effect.invisible(20, DamageSink.none()));
        cloakedFirst.apply(Effect.revealed(10, DamageSink.none()));
        float whileRevealed = resolved(cloakedFirst, EnemyStat.STEALTH);
        tickTimes(cloakedFirst, 10);

        assertThat(revealedFirst.activeKinds()).containsExactly(EffectKind.REVEALED);
        assertThat(whileRevealed).isZero();
        assertThat(resolved(cloakedFirst, EnemyStat.STEALTH)).isEqualTo(1f);
    }

    @Test
    void anInvisibleEnemyCanTakeBacklashWithoutLosingItsCloak() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.invisible(20, DamageSink.none()));

        effects.apply(Effect.backlash(20, 1f, DamageSink.none()));

        assertThat(effects.activeKinds()).contains(EffectKind.INVISIBLE, EffectKind.BACKLASH);
    }

    @Test
    void aDeadZoneTakesSpiritToItsLowestAndLeavesHealsAndShieldsOn() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(0.3f, 100, DamageSink.none()));

        effects.apply(Effect.deadZone(10, DamageSink.none()));
        effects.apply(Effect.heal(5, 100, DamageSink.none()));

        assertThat(StatCurves.restoreFactor(resolved(effects, EnemyStat.SPIRIT))).isZero();
        assertThat(effects.activeKinds()).contains(EffectKind.SHIELD, EffectKind.HEAL, EffectKind.DEAD_ZONE);
    }

    @Test
    void aHoldBuildsAStackEveryPaceUpToItsCapAndLosesNone() {
        int pace = 4;
        int cap = 3;
        ActiveEffects effects = new ActiveEffects();

        int afterOnePace = 0;
        for (int tick = 1; tick <= pace * (cap + 2); tick++) {
            effects.hold(EffectKind.TOLL, pace, cap, Effect.FADE_STEP_TICKS);
            effects.tick();
            if (tick == pace) {
                afterOnePace = effects.stacks(EffectKind.TOLL);
            }
        }

        assertThat(afterOnePace).isEqualTo(1);
        assertThat(effects.stacks(EffectKind.TOLL)).isEqualTo(cap);
    }

    @Test
    void ofTwoHoldsInOneTickTheQuickerPaceAndTheHigherCapCountAndNeverAddUp() {
        int pace = 4;
        ActiveEffects effects = new ActiveEffects();

        for (int tick = 0; tick < pace * 6; tick++) {
            effects.hold(EffectKind.TOLL, pace, 3, Effect.FADE_STEP_TICKS);
            effects.hold(EffectKind.TOLL, 2 * pace, 5, Effect.FADE_STEP_TICKS);
            effects.tick();
        }

        assertThat(effects.stacks(EffectKind.TOLL)).isEqualTo(5);
    }

    @Test
    void aHoldKeepsStacksPastItsCapWithoutBuildingMore() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.toll(4));

        for (int tick = 0; tick < 20; tick++) {
            effects.hold(EffectKind.TOLL, 1, 2, Effect.FADE_STEP_TICKS);
            effects.tick();
        }

        assertThat(effects.stacks(EffectKind.TOLL)).isEqualTo(4);
    }

    @Test
    void onceNoLongerHeldACountLosesAStackEveryFadeStepTheHolderSet() {
        int step = 7;
        ActiveEffects effects = new ActiveEffects();
        for (int tick = 0; tick < 3; tick++) {
            effects.hold(EffectKind.TOLL, 1, 3, step);
            effects.tick();
        }
        effects.tick();

        tickTimes(effects, step);
        int afterOneStep = effects.stacks(EffectKind.TOLL);
        tickTimes(effects, 2 * step);

        assertThat(afterOneStep).isEqualTo(2);
        assertThat(effects.has(EffectKind.TOLL)).isFalse();
    }

    @Test
    void whateverAddsToACountAfterwardsItKeepsItsSlowestFadeStepUntilItIsGone() {
        int slow = 3 * Effect.FADE_STEP_TICKS;
        ActiveEffects applied = new ActiveEffects();
        ActiveEffects held = new ActiveEffects();
        for (ActiveEffects effects : List.of(applied, held)) {
            effects.apply(Effect.toll(2).withFadeTicks(slow));
        }

        applied.apply(Effect.toll(1));
        held.hold(EffectKind.TOLL, 1, 3, Effect.FADE_STEP_TICKS);
        held.tick();
        tickTimes(applied, Effect.HOLD_TICKS + slow - 1);
        tickTimes(held, Effect.HOLD_TICKS + slow - 2);

        assertThat(List.of(applied, held)).allSatisfy(effects -> {
            assertThat(effects.stacks(EffectKind.TOLL)).isEqualTo(3);
            effects.tick();
            assertThat(effects.stacks(EffectKind.TOLL)).isEqualTo(2);
        });
    }

    @Test
    void whileHeldACountShowsNoTimeAndOnceFadingItShowsTheTimeToItsNextLoss() {
        ActiveEffects effects = new ActiveEffects();
        effects.hold(EffectKind.TOLL, 1, 2, Effect.FADE_STEP_TICKS);
        effects.tick();
        boolean heldShowsTime = effects.remainingTicks(EffectKind.TOLL).isPresent();
        effects.tick();

        assertThat(heldShowsTime).isFalse();
        assertThat(effects.isHeld(EffectKind.TOLL)).isFalse();
        assertThat(effects.remainingTicks(EffectKind.TOLL)).hasValue(Effect.FADE_STEP_TICKS - 1);
    }

    @Test
    void twoPoolsHoldingOneMarkBuildItAtOnePace() {
        ActiveEffects one = new ActiveEffects();
        ActiveEffects two = new ActiveEffects();
        one.apply(Effect.burn(Damage.magic(fuelBurningFor(200)), DamageSink.none()));
        two.apply(Effect.burn(Damage.magic(fuelBurningFor(200)), DamageSink.none()));
        two.apply(Effect.soulfire(Damage.magic(fuelBurningFor(200)), DamageSink.none()));

        tickTimes(one, 100);
        tickTimes(two, 100);

        assertThat(two.stacks(EffectKind.SCORCHED)).isEqualTo(one.stacks(EffectKind.SCORCHED));
    }

    @Test
    void consumingAnEffectEndsItOnceAndTellsWhetherThereWasOne() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.priority(100, DamageSink.none()));

        assertThat(effects.consume(EffectKind.PRIORITY)).isTrue();
        assertThat(effects.consume(EffectKind.PRIORITY)).isFalse();
    }

    @Test
    void bleedingDealsPhysicalDamageForEveryCellTravelledAndAtItsLeastPaceWhileStopped() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> received = new ArrayList<>();
        effects.apply(Effect.bleeding(100, 100, recordingSink(received)));

        effects.tick(0.5f);
        List<Damage> walking = List.copyOf(received);
        received.clear();
        tickTimes(effects, Math.round(TickRate.TICKS_PER_SECOND));

        assertThat(walking).containsExactly(Damage.physical(50));
        assertThat(received).allMatch(hit -> hit.type() == DamageType.PHYSICAL);
        assertThat((float) received.stream().mapToInt(Damage::amount).sum())
                .isCloseTo(100 * Effect.BLEED_LEAST_PACE, within(1f));
    }

    @Test
    void bleedingCarriesTheFractionOfAUnitItCouldNotDealYet() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> received = new ArrayList<>();
        effects.apply(Effect.bleeding(10, 100, recordingSink(received)));

        for (int i = 0; i < 6; i++) {
            effects.tick(0.09f);
        }

        assertThat(received.stream().mapToInt(Damage::amount).sum()).isEqualTo(5);
    }

    @Test
    void bleedingEndsWhenItsTimeIsUp() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> received = new ArrayList<>();
        effects.apply(Effect.bleeding(100, 2, recordingSink(received)));

        effects.tick(0.5f);
        effects.tick(0.5f);

        assertThat(effects.activeKinds()).isEmpty();
        assertThat(received).hasSize(2);
    }

    @Test
    void everyBleedDealsItsOwnDamageOnItsOwnClockToItsOwnSink() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> strong = new ArrayList<>();
        List<Damage> weak = new ArrayList<>();
        effects.apply(Effect.bleeding(300, 2, recordingSink(strong)));
        effects.tick(1f);
        effects.apply(Effect.bleeding(100, 3, recordingSink(weak)));
        effects.apply(Effect.bleeding(100, 3, recordingSink(weak)));
        int carried = effects.stacks(EffectKind.BLEEDING);

        effects.tick(1f);
        int left = effects.stacks(EffectKind.BLEEDING);
        effects.tick(2f);
        effects.tick(1f);

        assertThat(carried).isEqualTo(3);
        assertThat(left).isEqualTo(2);
        assertThat(strong).containsExactly(Damage.physical(300), Damage.physical(300));
        assertThat(weak.stream().mapToInt(Damage::amount).sum()).isEqualTo(2 * (100 + 200 + 100));
        assertThat(effects.activeKinds()).isEmpty();
    }

    @Test
    void aBleedThatComesInShortenedLeavesTheClockOfTheOneAlreadyThere() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.bleeding(100, 10, DamageSink.none()));

        effects.apply(Effect.bleeding(100, 10, DamageSink.none()).retimedBy(0.5f));

        assertThat(effects.find(EffectKind.BLEEDING).orElseThrow().bleeds()).extracting(Bleed::remainingTicks).containsExactly(10, 5);
    }

    @Test
    void aCleanseOfOneStackLiftsOneBleedAndAWholeCleanseEveryOne() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.bleeding(100, 50, DamageSink.none()));
        effects.apply(Effect.bleeding(100, 50, DamageSink.none()));

        effects.lift(Cleanse.strongestStack());
        int afterOne = effects.stacks(EffectKind.BLEEDING);
        effects.lift(Cleanse.everyDebuff());

        assertThat(afterOne).isEqualTo(1);
        assertThat(effects.has(EffectKind.BLEEDING)).isFalse();
    }

    @Test
    void soulfireIsAPoolOfItsOwnThatStacksWithBurnAndEarnsBothScorchedAndSickened() {
        ActiveEffects effects = new ActiveEffects();
        List<Damage> burn = new ArrayList<>();
        List<Damage> soul = new ArrayList<>();
        effects.apply(Effect.burn(Damage.magic(100), recordingSink(burn)));
        effects.apply(Effect.soulfire(Damage.magic(100), recordingSink(soul)));

        effects.tick();

        assertThat(effects.activeKinds()).contains(EffectKind.BURN, EffectKind.SOULFIRE, EffectKind.SCORCHED,
                EffectKind.SICKENED);
        assertThat(burn).isNotEmpty();
        assertThat(soul).isNotEmpty();
        assertThat(effects.stacks(EffectKind.SICKENED)).isEqualTo(1);
    }

    @Test
    void aTowerCanAddScorchedStacksDirectlyAndTheyWearOffLikeAnyOther() {
        ActiveEffects effects = new ActiveEffects();

        effects.apply(Effect.scorched(3));
        effects.apply(Effect.scorched(2));

        assertThat(effects.stacks(EffectKind.SCORCHED)).isEqualTo(5);
        assertThat(resolved(effects, EnemyStat.RESILIENCE)).isEqualTo(-5f);
    }

    @Test
    void aPlainStatDebuffNeedsOnlyItsKindRow() {
        for (EffectKind kind : EffectKind.values()) {
            if (!kind.isCount()) {
                continue;
            }
            ActiveEffects effects = new ActiveEffects();
            effects.apply(Effect.counting(kind, 2));
            BaseStats<EnemyStat> base = BaseStats.defaults(EnemyStat.class).with(EnemyStat.ARMOR, 50f)
                    .with(EnemyStat.MAGIC_RESIST, 50f).with(EnemyStat.MOVE_SPEED, 2f);

            StatSheet live = new StatSheet(base, effects::contributeTo);
            StatSheet row = new StatSheet(base, kind.modifiersAt(2)::applyTo);

            for (EnemyStat stat : EnemyStat.values()) {
                assertThat(live.value(stat)).as("%s %s", kind, stat).isEqualTo(row.value(stat));
            }
        }
    }

    @Test
    void aTickNamesTheEffectBehindEachDamageBeforeItLands() {
        ActiveEffects effects = new ActiveEffects();
        List<String> heard = new ArrayList<>();
        effects.apply(Effect.burn(Damage.magic(100), _ -> heard.add("damage")));

        effects.tick(0f, kind -> heard.add(kind.title()));

        assertThat(heard).containsExactly(EffectKind.BURN.title(), "damage");
    }

    /** Every kind whose row says each of its stacks that arrives is counted. */
    private static Stream<EffectKind> talliedKinds() {
        return Arrays.stream(EffectKind.values()).filter(kind -> kind.rule().tags().contains(EffectTag.TALLIED));
    }

    @ParameterizedTest
    @MethodSource("talliedKinds")
    void everyStackOfATalliedKindThatIsAppliedRaisesItsTallyAlsoWhenTheKindIsFull(EffectKind kind) {
        ActiveEffects effects = new ActiveEffects();

        effects.apply(Effect.counting(kind, kind.maxStacks()));
        effects.apply(Effect.counting(kind, kind.maxStacks()));

        assertThat(effects.stacks(kind)).isEqualTo(kind.maxStacks());
        assertThat(effects.tallies().count(kind)).isEqualTo(2 * kind.maxStacks());
    }

    @ParameterizedTest
    @MethodSource("talliedKinds")
    void aHoldOfATalliedKindRaisesItsTallyAtItsPaceAlsoOnceTheHoldsLevelIsReached(EffectKind kind) {
        ActiveEffects effects = new ActiveEffects();
        int pace = 3;
        int paces = 4;

        for (int t = 0; t < pace * paces; t++) {
            effects.hold(kind, pace, 1, Effect.FADE_STEP_TICKS);
            effects.tick();
        }

        assertThat(effects.stacks(kind)).isEqualTo(1);
        assertThat(effects.tallies().count(kind)).isEqualTo(paces);
    }

    @Test
    void aStackOfAKindThatIsNotTalliedRaisesNoTally() {
        ActiveEffects effects = new ActiveEffects();
        EffectKind untallied = Arrays.stream(EffectKind.values())
                .filter(kind -> kind.isCount() && !kind.rule().tags().contains(EffectTag.TALLIED)).findFirst()
                .orElseThrow();

        effects.apply(Effect.counting(untallied, 1));

        assertThat(effects.tallies().count(untallied)).isZero();
    }

    private static Stream<List<Effect>> reapplications() {
        DamageSink none = DamageSink.none();
        return Stream.of(
                List.of(Effect.chill(0.3f, 10, none), Effect.chill(0.3f, 10, none)),
                List.of(Effect.chill(0.3f, 10, none), Effect.chill(0.5f, 10, none)),
                List.of(Effect.vulnerable(1, 100, none), Effect.vulnerable(1, 100, none)),
                List.of(Effect.shares(EffectKind.SINGED, 2, 40, none), Effect.shares(EffectKind.SINGED, 2, 40, none)),
                List.of(Effect.heal(3, 40, none), Effect.heal(5, 40, none)),
                List.of(Effect.burn(Damage.magic(1_000), none), Effect.burn(Damage.magic(1_000), none)),
                List.of(Effect.dazed(5, none), Effect.dazed(20, none)),
                List.of(Effect.blight(40, 0.01f, 0.1f, 0.5f, none), Effect.blight(40, 0.01f, 0.1f, 0.5f, none)));
    }

    @ParameterizedTest
    @MethodSource("reapplications")
    void anApplicationThatSaysTheStatsStandLeavesEveryStatAsItWas(List<Effect> applications) {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(applications.get(0));
        for (int tick = 0; tick < 8; tick++) {
            effects.tick();
        }
        float[] before = new float[EnemyStat.values().length];
        for (EnemyStat stat : EnemyStat.values()) {
            before[stat.ordinal()] = resolved(effects, stat);
        }

        boolean changed = effects.apply(applications.get(1));

        if (!changed) {
            for (EnemyStat stat : EnemyStat.values()) {
                assertThat(resolved(effects, stat)).as(stat.name()).isEqualTo(before[stat.ordinal()]);
            }
        }
    }
}
