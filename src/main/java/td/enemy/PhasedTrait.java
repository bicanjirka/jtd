package td.enemy;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.stat.StatModifiers;
import td.term.TermText;

import java.util.Optional;
import java.util.Set;

/** {@code trait}, what it does to stats and keeps out, in the phases {@code span} of its enemy's fight alone. */
public record PhasedTrait(PhaseSpan span, Trait trait) implements Trait, PhaseBound {

    @Override
    public int namedPhase() {
        return this.span.latestNamed();
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return this.span.holds(context.phase()) ? this.trait.modifiers(context) : StatModifiers.none();
    }

    @Override
    public Optional<ImmunityScope> immunityTo(EffectKind kind) {
        return this.trait.immunityTo(kind).map(scope -> scope.in(this.span));
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return this.span.holds(context.phase()) && this.trait.worksIn(context);
    }

    @Override
    public Set<TraitInput> reads() {
        return this.trait.reads();
    }

    @Override
    public TraitEntry entry() {
        TraitEntry always = this.trait.entry();
        return new TraitEntry(always.term(), always.immune(), TermText.of(this.span.told() + ": ").plus(always.text()),
                always.dormant());
    }
}
