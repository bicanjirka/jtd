package td.effect;

/** Its caster kneels for {@code durationTicks}, and is healed as it rises. */
public record KneelTemplate(int durationTicks) implements EffectTemplate {

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.timed(EffectKind.KNEELING, this.durationTicks, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.KNEELING;
    }
}
