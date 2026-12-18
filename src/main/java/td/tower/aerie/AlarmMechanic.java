package td.tower.aerie;

import td.path.FinishLine;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** Alarm: while any enemy is about to leak or close to its exit, the nest loads faster. */
public final class AlarmMechanic implements AerieMechanic {

    /** How near its exit, along its own lane, an enemy sounds the Alarm even before it is about to leak. */
    public static final float REACH_CELLS = 4f;
    /** What the Alarm adds to the pace the nest loads at, beside its attack speed. */
    public static final float FASTER = 0.5f;

    @Override
    public AerieSpec refineSpec(AerieSpec spec) {
        return spec.withAlarm();
    }

    @Override
    public TermText describe() {
        return TermText.of("while any enemy has walked " + TermNumbers.percent(FinishLine.SHARE)
                + " of its lane or is within " + TermNumbers.cells(REACH_CELLS) + " of its exit, the ").plus(TowerTerm.ALARM).plus(" sounds: the ").plus(TowerTerm.NEST)
                .plus(" loads " + TermNumbers.percent(FASTER) + " faster");
    }
}
