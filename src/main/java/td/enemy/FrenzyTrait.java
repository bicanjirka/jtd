package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/** It walks {@code faster} times as fast, with {@code proofLost} less armor and magic resist. */
public record FrenzyTrait(float faster, float proofLost) implements Trait {

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return StatModifiers.of(EnemyStat.MOVE_SPEED, StatModifier.times(this.faster))
                .and(EnemyStat.ARMOR, StatModifier.flat(-this.proofLost))
                .and(EnemyStat.MAGIC_RESIST, StatModifier.flat(-this.proofLost));
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.FRENZY, TermText.of(EnemyStat.MOVE_SPEED).plus(" " + TermNumbers.times(this.faster) + ", ")
                .plus(EnemyStat.ARMOR).plus(" and ").plus(EnemyStat.MAGIC_RESIST)
                .plus(" " + TermNumbers.signed(-this.proofLost)));
    }
}
