package td.effect;

import td.damage.AttackOrigin;

/** A stack of En Garde, held until its carrier dies; only an ability gives it, so this is where it is built. */
public record EnGardeTemplate() implements EffectTemplate {

    @Override
    public Effect toEffect(DamageSink sink) {
        return new Effect(EffectKind.EN_GARDE, Effect.LASTING_TICKS, Effect.LASTING_TICKS, sink, AttackOrigin.none(),
                new EffectDynamics.Stacks(1, Effect.FADE_STEP_TICKS, false));
    }

    @Override
    public EffectKind kind() {
        return EffectKind.EN_GARDE;
    }
}
