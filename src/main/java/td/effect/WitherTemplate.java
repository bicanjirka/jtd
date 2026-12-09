package td.effect;

/** No regeneration above zero for {@code durationTicks}: a weakness an enemy's own ability puts on it. */
public record WitherTemplate(int durationTicks) implements EffectTemplate {

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.withered(this.durationTicks, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.WITHERED;
    }
}
