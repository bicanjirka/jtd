package td.effect;

/**
 * A shield that holds until broken, of {@code healthSharePerPoint} of its caster's full health for each point of agility
 * the caster has; worth nothing until {@link #sizedFor} sizes it.
 */
public record AgilityShieldTemplate(float healthSharePerPoint) implements EffectTemplate {

    @Override
    public ShieldTemplate sizedFor(int healthPoints, float agility) {
        return ShieldTemplate.untilBroken(this.healthSharePerPoint * healthPoints * Math.max(0f, agility));
    }

    @Override
    public Effect toEffect(DamageSink sink) {
        return ShieldTemplate.untilBroken(0f).toEffect(sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.SHIELD;
    }
}
