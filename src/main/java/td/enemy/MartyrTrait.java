package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/**
 * From {@code phase} of its fight on, the first being 0, it goes without {@code armor} and {@code magicResist} and
 * walks {@code speed} times as fast.
 */
public record MartyrTrait(int phase, float armor, float magicResist, float speed) implements Trait, PhaseBound {

    @Override
    public int namedPhase() {
        return this.phase;
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        if (!this.worksIn(context)) {
            return StatModifiers.none();
        }
        return StatModifiers.of(EnemyStat.ARMOR, StatModifier.flat(-this.armor))
                .and(EnemyStat.MAGIC_RESIST, StatModifier.flat(-this.magicResist))
                .and(EnemyStat.MOVE_SPEED, StatModifier.times(this.speed));
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return context.phase() >= this.phase;
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.MARTYR, TermText.of("from phase " + TermNumbers.number(this.phase + 1) + " on: ")
                .plus(EnemyStat.ARMOR).plus(" " + TermNumbers.signed(-this.armor) + ", ")
                .plus(EnemyStat.MAGIC_RESIST).plus(" " + TermNumbers.signed(-this.magicResist) + " and ")
                .plus(EnemyStat.MOVE_SPEED).plus(" " + TermNumbers.times(this.speed)));
    }
}
