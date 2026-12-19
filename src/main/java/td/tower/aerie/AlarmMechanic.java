package td.tower.aerie;

import td.path.FinishLine;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** Alarm: while any enemy is about to leak or close to its exit, the nest loads faster. */
public final class AlarmMechanic implements AerieMechanic {

    /** The freezes a second of it charges a stone's spell as. */
    public static final float CHARGE_FREEZES = 1f;

    private final float faster;

    /** An Alarm that adds {@code faster} to the pace the nest loads at, beside its attack speed. */
    public AlarmMechanic(float faster) {
        this.faster = faster;
    }

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withAlarm(this.faster);
    }

    @Override
    public TermText describe() {
        return TermText.of("while any enemy has walked " + TermNumbers.percent(FinishLine.SHARE)
                + " of its lane or is within " + TermNumbers.cells(FinishLine.REACH_CELLS) + " of its exit, the ").plus(TowerTerm.ALARM).plus(" sounds: the ").plus(TowerTerm.NEST)
                .plus(" loads " + TermNumbers.percent(this.faster) + " faster");
    }
}
