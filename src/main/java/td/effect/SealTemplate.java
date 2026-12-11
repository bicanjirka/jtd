package td.effect;

/** Its caster lies sealed for {@code durationTicks}. */
public record SealTemplate(int durationTicks) implements EffectTemplate {

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.timed(EffectKind.SEALED, this.durationTicks, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.SEALED;
    }
}
