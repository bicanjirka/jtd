package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/** It goes without {@code armor} and {@code magicResist} and walks {@code speed} times as fast. */
public record MartyrTrait(float armor, float magicResist, float speed) implements Trait {

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return StatModifiers.of(EnemyStat.ARMOR, StatModifier.flat(-this.armor))
                .and(EnemyStat.MAGIC_RESIST, StatModifier.flat(-this.magicResist))
                .and(EnemyStat.MOVE_SPEED, StatModifier.times(this.speed));
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.MARTYR, TermText.of(EnemyStat.ARMOR).plus(" " + TermNumbers.signed(-this.armor) + ", ")
                .plus(EnemyStat.MAGIC_RESIST).plus(" " + TermNumbers.signed(-this.magicResist) + " and ")
                .plus(EnemyStat.MOVE_SPEED).plus(" " + TermNumbers.times(this.speed)));
    }
}
