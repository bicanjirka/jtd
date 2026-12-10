package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/**
 * A Hivemind that hears the whole hive: armor and magic resist for every other enemy on the board, wherever it stands
 * and however many, so it is worn down only as the wave thins.
 */
public record WholeHiveTrait(float resistPerAlly) implements Trait {

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        if (context.alliesOnBoard() == 0) {
            return StatModifiers.none();
        }
        StatModifier bonus = StatModifier.flat(this.resistPerAlly * context.alliesOnBoard());
        return StatModifiers.of(EnemyStat.ARMOR, bonus).and(EnemyStat.MAGIC_RESIST, bonus);
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.ALLIES);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.HIVEMIND, TermText.of("+" + TermNumbers.number(this.resistPerAlly)
                + " armor and magic resist for every other enemy on the board, however many"));
    }
}
