package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/** From {@code phase} of its fight on, the first being 0, it walks {@code speed} times as fast. */
public record ProcessionTrait(int phase, float speed) implements Trait, PhaseBound {

    @Override
    public int namedPhase() {
        return this.phase;
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return this.worksIn(context) ? StatModifiers.of(EnemyStat.MOVE_SPEED, StatModifier.times(this.speed))
                : StatModifiers.none();
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return context.phase() >= this.phase;
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.PROCESSION, TermText.of("from phase " + TermNumbers.number(this.phase + 1) + " on: ")
                .plus(EnemyStat.MOVE_SPEED).plus(" " + TermNumbers.times(this.speed)));
    }
}
