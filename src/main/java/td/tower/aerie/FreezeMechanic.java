package td.tower.aerie;

import td.effect.EffectKind;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerStat;
import td.tower.TowerStats;
import td.util.TickRate;

import java.util.Set;

/**
 * Freeze: every missile that hits freezes its enemy. It names what every Aerie does from the start; the freeze itself
 * is how a missile lands, so the tower holds no check for it.
 */
public final class FreezeMechanic implements AerieMechanic {

    @Override
    public Set<Term> applies() {
        return Set.of(EffectKind.FREEZE);
    }

    @Override
    public TermText describe() {
        return TermText.of("every missile that hits applies ").plus(EffectKind.FREEZE).plus(", unless a ")
                .plus(EffectKind.SHIELD).plus(" takes the whole hit");
    }

    @Override
    public TermText describe(TowerStats stats) {
        float seconds = stats.value(TowerStat.FREEZE_DURATION) / TickRate.TICKS_PER_SECOND;
        return TermText.of("every missile that hits applies ").plus(EffectKind.FREEZE)
                .plus(" for " + TermNumbers.seconds(seconds) + ", unless a ").plus(EffectKind.SHIELD)
                .plus(" takes the whole hit");
    }
}
