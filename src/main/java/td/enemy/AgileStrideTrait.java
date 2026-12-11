package td.enemy;

import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.stat.StatModifiers;
import td.term.TermNumbers;
import td.term.TermText;

import java.util.Set;

/** From the phase {@code fromPhase} of its fight on, a percent more speed for every {@code agilityPerPercent} of agility. */
public record AgileStrideTrait(int fromPhase, float agilityPerPercent) implements Trait, PhaseBound {

    @Override
    public int namedPhase() {
        return this.fromPhase;
    }

    private static final float PERCENT = 0.01f;

    @Override
    public StatModifiers<EnemyStat> modifiers(TraitContext context) {
        if (!this.worksIn(context)) {
            return StatModifiers.none();
        }
        float percents = Math.max(0f, context.farmed().agility()) / this.agilityPerPercent;
        return StatModifiers.of(EnemyStat.MOVE_SPEED, StatModifier.percent(PERCENT * percents));
    }

    @Override
    public boolean worksIn(TraitContext context) {
        return context.phase() >= this.fromPhase;
    }

    @Override
    public Set<TraitInput> reads() {
        return Set.of(TraitInput.FARMED);
    }

    @Override
    public TraitEntry entry() {
        return TraitEntry.of(TraitTerm.QUICKSTEP, TermText.of("from phase " + (this.fromPhase + 1) + " of its fight: ")
                .plus(EnemyStat.MOVE_SPEED).plus(" +1% for every " + TermNumbers.number(this.agilityPerPercent) + " ")
                .plus(EnemyStat.AGILITY));
    }
}
