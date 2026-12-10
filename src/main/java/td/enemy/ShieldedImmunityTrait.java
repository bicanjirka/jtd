package td.enemy;

import td.effect.EffectKind;

import java.util.Set;

/**
 * {@code kinds} never take hold on this enemy while a shield holds on it, and one raised lifts those already there; once
 * the shield is gone they land again.
 */
public record ShieldedImmunityTrait(TraitTerm term, Set<EffectKind> kinds) implements Trait {

    public ShieldedImmunityTrait {
        kinds = Set.copyOf(kinds);
    }

    /** Neither slowed nor stopped while its shield holds. */
    public static ShieldedImmunityTrait unstoppable() {
        return new ShieldedImmunityTrait(TraitTerm.UNSTOPPABLE, Set.of(EffectKind.CHILL, EffectKind.FREEZE,
                EffectKind.DAZED, EffectKind.ANCHORED, EffectKind.DRAGGED, EffectKind.TARRED));
    }

    @Override
    public ImmunityScope immunityTo(EffectKind kind) {
        return this.kinds.contains(kind) ? ImmunityScope.WHILE_SHIELDED : ImmunityScope.NONE;
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return context.effects().contains(EffectKind.SHIELD);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(this.term, this.term.describe());
    }
}
