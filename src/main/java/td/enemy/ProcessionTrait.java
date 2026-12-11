package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/** It walks {@code speed} times as fast. */
public record ProcessionTrait(float speed) implements Trait {

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return StatModifiers.of(EnemyStat.MOVE_SPEED, StatModifier.times(this.speed));
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.PROCESSION, TermText.of(EnemyStat.MOVE_SPEED).plus(" " + TermNumbers.times(this.speed)));
    }
}
