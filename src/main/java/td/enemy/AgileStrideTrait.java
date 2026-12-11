package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/** A percent more speed for every {@code agilityPerPercent} of agility. */
public record AgileStrideTrait(float agilityPerPercent) implements Trait {

    private static final float PERCENT = 0.01f;

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        float percents = Math.max(0f, context.farmed().agility()) / this.agilityPerPercent;
        return StatModifiers.of(EnemyStat.MOVE_SPEED, StatModifier.percent(PERCENT * percents));
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.FARMED);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.QUICKSTEP, TermText.of(EnemyStat.MOVE_SPEED).plus(" +1% for every " + TermNumbers.number(this.agilityPerPercent) + " ")
                .plus(EnemyStat.AGILITY));
    }
}
