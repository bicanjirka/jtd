package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.Set;

/**
 * Agility it farms: some for every cell it walks, less for each crit that counts, and a point for each point of spirit above zero or below.
 */
public record FarmedAgilityTrait(float perCell, float perCrit) implements Trait {

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        Farmed farmed = context.farmed();
        return StatModifiers.of(EnemyStat.AGILITY, StatModifier.flat(this.perCell * farmed.cellsWalked()
                - this.perCrit * farmed.critsCounted() + farmed.spirit()));
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.FARMED);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.FOOTWORK, TermText.of(EnemyStat.AGILITY)
                .plus(" " + TermNumbers.signed(this.perCell) + " for each cell it walks and "
                        + TermNumbers.signed(-this.perCrit) + " for a crit, at most once every "
                        + TermNumbers.seconds(Farmed.CRIT_REST_TICKS / TickRate.TICKS_PER_SECOND) + "; as much more as it has ")
                .plus(EnemyStat.SPIRIT).plus(", or less if that is below zero"));
    }
}
