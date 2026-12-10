package td.effect;

import td.damage.DamageType;
import td.damage.DamageUnits;

import java.util.Optional;

/**
 * A shield that absorbs up to {@code points} of damage for {@code durationTicks}, or until broken. {@code restrictedTo}, when present,
 * limits it to one {@link DamageType}.
 *
 * @param healthShare the share of its caster's full health it absorbs, worth nothing until {@link #sizedFor} sizes it
 * @param holdsAll    whether nothing goes past it, neither damage over time nor a hit that pierces shields
 */
public record ShieldTemplate(float points, float healthShare, int durationTicks, Optional<DamageType> restrictedTo,
                             boolean holdsAll) implements EffectTemplate {

    public ShieldTemplate(float points, int durationTicks) {
        this(points, durationTicks, Optional.empty());
    }

    private ShieldTemplate(float points, int durationTicks, Optional<DamageType> restrictedTo) {
        this(points, 0f, durationTicks, restrictedTo, false);
    }

    /** A shield that holds until its points are spent. */
    public static ShieldTemplate untilBroken(float points) {
        return new ShieldTemplate(points, Effect.LASTING_TICKS);
    }

    /** A shield of {@code share} of its caster's full health that holds until broken. */
    public static ShieldTemplate ofHealthUntilBroken(float share) {
        return new ShieldTemplate(0f, share, Effect.LASTING_TICKS, Optional.empty(), false);
    }

    /** A shield of {@code share} of its caster's full health against {@code only} damage, that holds until broken. */
    public static ShieldTemplate ofHealthUntilBroken(float share, DamageType only) {
        return new ShieldTemplate(0f, share, Effect.LASTING_TICKS, Optional.of(only), false);
    }

    /** A shield of {@code share} of its caster's full health that nothing goes past until it is broken. */
    public static ShieldTemplate ofHealthAgainstAll(float share) {
        return new ShieldTemplate(0f, share, Effect.LASTING_TICKS, Optional.empty(), true);
    }

    public static ShieldTemplate physicalOnly(float points, int durationTicks) {
        return new ShieldTemplate(points, durationTicks, Optional.of(DamageType.PHYSICAL));
    }

    public static ShieldTemplate magicOnly(float points, int durationTicks) {
        return new ShieldTemplate(points, durationTicks, Optional.of(DamageType.MAGIC));
    }

    public static ShieldTemplate magicOnlyUntilBroken(float points) {
        return new ShieldTemplate(points, Effect.LASTING_TICKS, Optional.of(DamageType.MAGIC));
    }

    @Override
    public Effect toEffect(DamageSink sink) {
        Effect effect = Effect.shield(DamageUnits.ofPoints(this.points), this.durationTicks, sink);
        Effect narrowed = this.restrictedTo.map(effect::withShieldRestrictedTo).orElse(effect);
        return this.holdsAll ? narrowed.withDynamics(narrowed.shieldPool().holdingAll()) : narrowed;
    }

    @Override
    public ShieldTemplate sizedFor(int healthPoints, float agility) {
        return new ShieldTemplate(this.points + this.healthShare * healthPoints, 0f, this.durationTicks, this.restrictedTo,
                this.holdsAll);
    }

    @Override
    public EffectKind kind() {
        return EffectKind.SHIELD;
    }
}
