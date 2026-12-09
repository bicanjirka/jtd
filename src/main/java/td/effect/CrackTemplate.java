package td.effect;

/** {@code stacks} stacks of {@link EffectKind#CRACKED}, for as long as a tower's crack lasts. */
public record CrackTemplate(int stacks) implements EffectTemplate {

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.cracked(this.stacks, EffectKind.CRACKED_TICKS, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.CRACKED;
    }
}
