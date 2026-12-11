package td.enemy;

import td.damage.DamageMix;
import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.stat.StatModifiers;
import td.zone.ZoneKind;

import java.util.Optional;
import java.util.Set;

/**
 * A passive, always-on modifier of an enemy's stats. Every method defaults to no effect, so an enemy
 * without traits needs no special case.
 * <p>
 * One instance is shared by every mob of a definition, so it holds no per-mob state; per-mob inputs arrive in
 * {@link TraitContext}.
 */
public interface Trait extends TraitTemplate {

    /** Already resolved: a fixed trait is the same for every mob. */
    @Override
    default Optional<Trait> resolvedFor(DamageMix mix) {
        return Optional.of(this);
    }

    /** What this trait adds to the mob's stat sheet; re-read whenever the sheet resolves. */
    default StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return StatModifiers.none();
    }

    /** When {@code kind} can't take hold on an enemy with this trait; empty if it always can. */
    default Optional<ImmunityScope> immunityTo(EffectKind kind) {
        return Optional.empty();
    }

    /** How far a ground zone of {@code kind} reaches an enemy with this trait. */
    default GroundReach groundReach(ZoneKind kind) {
        return GroundReach.FULL;
    }

    /** What of {@link TraitContext} its stats follow that the mob gathers only when a trait asks. */
    default Set<TraitInput> reads() {
        return Set.of();
    }
}
