package td.effect;

public record InvisibleTemplate(int durationTicks) implements EffectTemplate {

    /** Until something lifts it. */
    public static InvisibleTemplate untilLifted() {
        return new InvisibleTemplate(Effect.LASTING_TICKS);
    }

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.invisible(this.durationTicks, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.INVISIBLE;
    }
}
