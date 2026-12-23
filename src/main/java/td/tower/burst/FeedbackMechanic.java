package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** Feedback: what a crit of the Arc dealt flies home with a spark and earns as the passive's damage does. */
public final class FeedbackMechanic implements BurstMechanic {

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withArc(spec.arc().sendingCritsHome());
    }

    @Override
    public TermText describe() {
        return TermText.of("what an ").plus(TowerTerm.ARC).plus(" crit deals flies home with a spark: a ")
                .plus(TowerTerm.SPARK).plus(" for every " + TermNumbers.whole(ChargeRate.DAMAGE_PER_UNIT) + " damage");
    }
}
