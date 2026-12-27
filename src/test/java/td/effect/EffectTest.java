package td.effect;

import org.junit.jupiter.api.Test;
import td.damage.AttackOrigin;
import td.damage.Damage;
import td.damage.DamageType;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EffectTest {

    @Test
    void aBurnIsAFuelPool() {
        Effect burn = Effect.burn(Damage.magic(40), DamageSink.none());

        assertThat(burn.dynamics()).isInstanceOf(FuelPool.class);
        assertThat(burn.fuelLevel()).isEqualTo(40f);
        assertThat(burn.stacks()).isZero();
    }

    @Test
    void anImmunityToFreezingKeepsAFrostFreezeOffButNotARubyOne() {
        Set<EffectKind> immunities = Set.of(EffectKind.FREEZE);

        assertThat(Effect.freeze(20, DamageSink.none()).isKeptOffBy(immunities)).isTrue();
        assertThat(Effect.freeze(20, IceKind.RUBY, DamageSink.none()).isKeptOffBy(immunities)).isFalse();
    }

    @Test
    void anImmunityToBurningKeepsABurnOffButNotASoulfire() {
        Set<EffectKind> immunities = Set.of(EffectKind.BURN);

        assertThat(Effect.burn(Damage.magic(100), DamageSink.none()).isKeptOffBy(immunities)).isTrue();
        assertThat(Effect.soulfire(Damage.magic(100), DamageSink.none()).isKeptOffBy(immunities)).isFalse();
    }

    @Test
    void aChillIsASlowOfTheStrengthItCameWith() {
        Effect chill = Effect.chill(0.4f, 100, DamageSink.none());

        assertThat(chill.slowStrength()).isEqualTo(0.4f);
        assertThat(chill.fuelLevel()).isZero();
    }

    @Test
    void aShieldIsAPoolWithItsLimit() {
        Effect shield = Effect.shield(500f, 100, DamageSink.none()).withShieldRestrictedTo(DamageType.MAGIC);

        assertThat(shield.dynamics()).isInstanceOf(ShieldPool.class);
        assertThat(shield.shieldRemaining()).isEqualTo(500f);
        assertThat(shield.shieldMax()).isEqualTo(500f);
        assertThat(shield.shieldShares()).singleElement().satisfies(share -> assertThat(share.restrictedTo()).contains(DamageType.MAGIC));
        assertThat(shield.fuel()).isEmpty();
    }

    @Test
    void scalingAHealsTimeScalesEachSourcesShareAndTheEffectReadsTheLastOne() {
        Effect heal = Effect.heal(10, 40, DamageSink.none()).from(AttackOrigin.fresh());
        Effect both = StackingRules.joined(heal, Effect.heal(20, 10, DamageSink.none()).from(AttackOrigin.fresh()));

        Effect halved = both.retimedBy(0.5f);

        assertThat(halved.healShares()).extracting(HealShare::remainingTicks).containsExactly(20, 5);
        assertThat(halved.remainingTicks()).isEqualTo(20);
    }

    @Test
    void timePassingOnAShieldEndsTheShareThatRanOutAndKeepsTheOneThatLasts() {
        Effect lasting = Effect.shield(100f, Effect.LASTING_TICKS, DamageSink.none()).from(AttackOrigin.fresh());
        Effect both = StackingRules.joined(lasting, Effect.shield(100f, 10, DamageSink.none()).from(AttackOrigin.fresh()));

        Effect later = EffectTimes.after(both, 10).orElseThrow();

        assertThat(later.shieldShares()).singleElement()
                .satisfies(share -> assertThat(share.remainingTicks()).isEqualTo(Effect.LASTING_TICKS));
        assertThat(later.isLasting()).isTrue();
    }

    @Test
    void aVulnerableIsAShareWorthItsStacks() {
        Effect vulnerable = Effect.vulnerable(2, 60, DamageSink.none());

        assertThat(vulnerable.dynamics()).isInstanceOf(EffectDynamics.StackShares.class);
        assertThat(vulnerable.stacks()).isEqualTo(2);
        assertThat(vulnerable.stackShares()).singleElement().satisfies(share -> assertThat(share.stacks()).isEqualTo(2));
        assertThat(vulnerable.shieldShares()).isEmpty();
    }

    @Test
    void aFreezeIsAnEncasingOfFrost() {
        Effect freeze = Effect.freeze(30, DamageSink.none());

        assertThat(freeze.dynamics()).isEqualTo(new EffectDynamics.Encasing(IceKind.FROST));
        assertThat(freeze.stacks()).isZero();
    }

    @Test
    void aHealRestoresEveryTick() {
        Effect heal = Effect.heal(12, 40, DamageSink.none());

        assertThat(heal.dynamics()).isInstanceOf(EffectDynamics.HealOverTime.class);
        assertThat(heal.healPerTick()).isEqualTo(12);
    }

    @Test
    void aBleedIsDamageForEveryCellWalked() {
        Effect bleed = Effect.bleeding(6, 80, DamageSink.none());

        assertThat(bleed.bleeds()).singleElement().satisfies(one -> {
            assertThat(one.perCell()).isEqualTo(Damage.physical(6));
            assertThat(one.remainingTicks()).isEqualTo(80);
        });
    }

    @Test
    void changingStacksOnAPoolIsAProgrammingError() {
        Effect burn = Effect.burn(Damage.magic(40), DamageSink.none());

        assertThatThrownBy(() -> burn.withStacks(3, 60)).isInstanceOf(IllegalStateException.class);
    }
}
