package td.effect;

/** A last stand that lasts {@code durationTicks}. */
public record UnyieldingTemplate(int durationTicks) implements EffectTemplate {

    /** A last stand its carrier makes until it dies. */
    public static UnyieldingTemplate untilDeath() {
        return new UnyieldingTemplate(Effect.LASTING_TICKS);
    }

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.unyielding(this.durationTicks, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.UNYIELDING;
    }
}
