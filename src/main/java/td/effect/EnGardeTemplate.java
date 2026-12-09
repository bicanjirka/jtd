package td.effect;

/** En Garde, held until its carrier dies; only an ability gives it, so this is where it is built. */
public record EnGardeTemplate() implements EffectTemplate {

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.timed(EffectKind.EN_GARDE, Effect.LASTING_TICKS, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.EN_GARDE;
    }
}
