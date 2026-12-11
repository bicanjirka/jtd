package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/** {@code perFallen} less armor and magic resist for each body it called that was killed, {@code most} at most. */
public record SharedFaithTrait(float perFallen, float most) implements Trait {

    /** How many of the bodies it called must be killed before it has nothing left to take. */
    public int fallenToStrip() {
        return (int) Math.ceil(this.most / this.perFallen);
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        StatModifier less = StatModifier.flat(-Math.min(this.most, this.perFallen * context.calledFallen()));
        return StatModifiers.of(EnemyStat.ARMOR, less).and(EnemyStat.MAGIC_RESIST, less);
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.CALLED);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.SHARED_FAITH, TermText.of(EnemyStat.ARMOR).plus(" and ").plus(EnemyStat.MAGIC_RESIST)
                .plus(" " + TermNumbers.signed(-this.perFallen) + " for each enemy it called that is killed, by whatever kills it, down to "
                        + TermNumbers.signed(-this.most) + "; one that gets away takes nothing"));
    }
}
