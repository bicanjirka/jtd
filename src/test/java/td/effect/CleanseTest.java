package td.effect;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CleanseTest {

    private static final int TICKS = 100;

    @Test
    void theStrongestDebuffIsLiftedFirstInTheFixedOrder() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.chill(0.3f, TICKS, DamageSink.none()));
        effects.apply(Effect.sundered(2));
        effects.apply(Effect.freeze(TICKS, DamageSink.none()));
        effects.apply(Effect.hex(EffectKind.DOOM, TICKS, DamageSink.none()));

        effects.lift(Cleanse.strongestDebuff());
        boolean hexLiftedFirst = !effects.has(EffectKind.DOOM) && effects.has(EffectKind.FREEZE);
        effects.lift(Cleanse.strongestDebuff());
        boolean thenWhatStopsIt = !effects.has(EffectKind.FREEZE) && effects.has(EffectKind.CHILL);
        effects.lift(Cleanse.strongestDebuff());

        assertThat(hexLiftedFirst).isTrue();
        assertThat(thenWhatStopsIt).isTrue();
        assertThat(effects.activeKinds()).containsExactly(EffectKind.SUNDERED);
    }

    @Test
    void oneStackIsTakenFromAKindThatCounts() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.sundered(3));

        effects.lift(Cleanse.strongestStack());

        assertThat(effects.stacks(EffectKind.SUNDERED)).isEqualTo(2);
    }

    @Test
    void aBuffIsNeverLifted() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.shield(10f, TICKS, DamageSink.none()));
        effects.apply(Effect.sprinting(TICKS, DamageSink.none()));
        effects.apply(Effect.chill(0.3f, TICKS, DamageSink.none()));

        effects.lift(Cleanse.everyDebuff());

        assertThat(effects.activeKinds()).containsExactlyInAnyOrder(EffectKind.SHIELD, EffectKind.SPRINTING);
    }

    @Test
    void liftingTheColdLeavesWhateverElseHoldsTheCarrier() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.chill(0.3f, TICKS, DamageSink.none()));
        effects.apply(Effect.freeze(TICKS, DamageSink.none()));
        effects.apply(Effect.silenced(TICKS, DamageSink.none()));
        effects.apply(Effect.sundered(2));

        effects.lift(Cleanse.cold());

        assertThat(effects.activeKinds()).containsExactlyInAnyOrder(EffectKind.SILENCED, EffectKind.SUNDERED);
    }

    @Test
    void liftingTheSlowsTakesOneThatIsAWeaknessTooAndLeavesASilence() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.chill(0.3f, TICKS, DamageSink.none()));
        effects.apply(Effect.tarred(0.4f, TICKS, DamageSink.none()));
        effects.apply(Effect.silenced(TICKS, DamageSink.none()));
        effects.apply(Effect.sundered(2));

        effects.lift(Cleanse.slows());

        assertThat(effects.activeKinds()).containsExactlyInAnyOrder(EffectKind.SILENCED, EffectKind.SUNDERED);
    }

    @Test
    void liftingFromACleanCarrierChangesNothing() {
        ActiveEffects effects = new ActiveEffects();
        effects.apply(Effect.sprinting(TICKS, DamageSink.none()));

        List<EffectKind> lifted = effects.lift(Cleanse.strongestStack());

        assertThat(lifted).isEmpty();
        assertThat(effects.activeKinds()).containsExactly(EffectKind.SPRINTING);
    }
}
