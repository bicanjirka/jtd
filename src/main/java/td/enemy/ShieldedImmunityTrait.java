package td.enemy;

import td.effect.EffectKind;
import td.term.Side;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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

    /** No debuff and no hex takes hold while its shield does. */
    public static ShieldedImmunityTrait consecrated() {
        return new ShieldedImmunityTrait(TraitTerm.CONSECRATED, Arrays.stream(EffectKind.values())
                .filter(kind -> kind.side() == Side.DEBUFF).collect(Collectors.toUnmodifiableSet()));
    }

    @Override
    public Optional<ImmunityScope> immunityTo(EffectKind kind) {
        return this.kinds.contains(kind) ? Optional.of(ImmunityScope.WHILE_SHIELDED) : Optional.empty();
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
