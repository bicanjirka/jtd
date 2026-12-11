package td.enemy;

import td.effect.EffectKind;
import td.term.TermText;

/** {@code kind} never takes hold on this enemy once its fight is past its first phase; one it has by then runs out. */
public record PhasedImmunityTrait(EffectKind kind) implements Trait, PhaseBound {

    @Override
    public int namedPhase() {
        return 1;
    }

    @Override
    public ImmunityScope immunityTo(EffectKind incoming) {
        return incoming == this.kind ? ImmunityScope.PAST_FIRST_PHASE : ImmunityScope.NONE;
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return context.phase() > 0;
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.immunity(this.kind, TermText.of("from phase 2 on, immune to ").plus(this.kind));
    }
}
