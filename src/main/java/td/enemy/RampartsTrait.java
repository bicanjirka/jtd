package td.enemy;

import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/** {@code points} of plating and of insulation while it is neither frozen nor Dazed. */
public record RampartsTrait(float points) implements Trait {

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        if (!this.worksIn(context)) {
            return StatModifiers.none();
        }
        StatModifier more = StatModifier.flat(DamageUnits.ofPoints(this.points));
        return StatModifiers.of(EnemyStat.PLATING, more).and(EnemyStat.INSULATION, more);
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return !context.effects().contains(EffectKind.FREEZE) && !context.effects().contains(EffectKind.DAZED);
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.EFFECTS);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.RAMPARTS, TermText.of("+" + TermNumbers.number(this.points) + " ")
                .plus(EnemyStat.PLATING).plus(" and ").plus(EnemyStat.INSULATION)
                .plus(TermText.format(" while it has neither {} nor {}", EffectKind.FREEZE, EffectKind.DAZED)));
    }
}
