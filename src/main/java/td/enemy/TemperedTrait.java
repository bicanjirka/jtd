package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/**
 * Resilience for every crit it has lived through, up to {@code mostCrits} of them: crits break it only while they come
 * early, before it has hardened to them.
 */
public record TemperedTrait(float resiliencePerCrit, int mostCrits) implements Trait {

    public TemperedTrait {
        if (resiliencePerCrit <= 0f || mostCrits <= 0) {
            throw new IllegalArgumentException("A temper hardens, was " + resiliencePerCrit + " for " + mostCrits);
        }
    }

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        int crits = Math.min(this.mostCrits, context.critsSurvived());
        if (crits == 0) {
            return StatModifiers.none();
        }
        return StatModifiers.of(EnemyStat.RESILIENCE, StatModifier.flat(this.resiliencePerCrit * crits));
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.TEMPERED, TermText.of("+" + TermNumbers.number(this.resiliencePerCrit)
                + " resilience for every crit it survives, up to " + this.mostCrits + " of them"));
    }
}
