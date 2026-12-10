package td.effect;

/** A Daze of {@code durationTicks}, as long as the tenacity of whoever takes it makes that. */
public record DazeTemplate(int durationTicks) implements EffectTemplate {

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.dazed(this.durationTicks, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.DAZED;
    }
}
