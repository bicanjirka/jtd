package td.effect;

import td.damage.DamageUnits;

/**
 * Restores {@code pointsPerTick} points of health every tick for {@code durationTicks}.
 *
 * @param healthShare the share of its caster's full health it restores over its time, worth nothing until
 *                    {@link #sizedFor} sizes it
 */
public record HealTemplate(float pointsPerTick, float healthShare, int durationTicks) implements EffectTemplate {

    public HealTemplate(float pointsPerTick, int durationTicks) {
        this(pointsPerTick, 0f, durationTicks);
    }

    /** Restores {@code share} of its caster's full health in all. */
    public static HealTemplate ofHealth(float share, int durationTicks) {
        return new HealTemplate(0f, share, durationTicks);
    }

    /** {@code share} of it, over as long. */
    public HealTemplate part(float share) {
        return new HealTemplate(this.pointsPerTick * share, this.healthShare * share, this.durationTicks);
    }

    @Override
    public HealTemplate sizedFor(int healthPoints, float agility) {
        return new HealTemplate(this.pointsPerTick + this.healthShare * healthPoints / this.durationTicks, this.durationTicks);
    }

    @Override
    public Effect toEffect(DamageSink sink) {
        return Effect.heal(DamageUnits.ofPoints(this.pointsPerTick), this.durationTicks, sink);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.HEAL;
    }
}
