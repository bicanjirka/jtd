package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

/** Runs {@code faster} by a share of its speed while it charges a wall ({@link WallChargeRule}). */
public record ChargeSpeedTrait(float faster) implements Trait {

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        return this.worksIn(context) ? StatModifiers.of(EnemyStat.MOVE_SPEED, StatModifier.times(1f + this.faster))
                : StatModifiers.none();
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return context.spurred();
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.BLOODLUST, TermText.of("while it charges a wall, ").plus(EnemyStat.MOVE_SPEED)
                .plus(" " + TermNumbers.signedPercent(this.faster)));
    }
}
