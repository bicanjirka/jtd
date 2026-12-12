package td.enemy;

import td.effect.EffectKind;
import td.term.TermText;

import java.util.Optional;

/** {@code kind} takes hold on this enemy only while a rule of its fight drives it on, as a charge does. */
public record UnspurredImmunityTrait(EffectKind kind) implements Trait {

    @Override
    public Optional<ImmunityScope> immunityTo(EffectKind incoming) {
        return incoming == this.kind ? Optional.of(ImmunityScope.UNLESS_SPURRED) : Optional.empty();
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return !context.spurred();
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.immunity(this.kind, TermText.of("immune to ").plus(this.kind).plus(" but while it charges"));
    }
}
