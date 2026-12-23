package td.tower.burst;

import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

import java.util.Set;

/**
 * Stormcaller: its stones and its Arc tag what they damage with Static, which discharges once the enemy is badly hurt;
 * past that, the stack each of its own hits adds discharges at once.
 */
public final class StaticMechanic implements BurstMechanic {

    /** A tagged enemy discharges at this share of its health or less. */
    public static final float DISCHARGE_AT = 0.1f;

    private final float dischargePoints;

    /** One stack discharges {@code dischargePoints} points of magic damage. */
    public StaticMechanic(float dischargePoints) {
        this.dischargePoints = dischargePoints;
    }

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withPassive(Passive.STATIC, this.dischargePoints);
    }

    @Override
    public Set<Term> applies() {
        return Set.of(TowerTerm.STATIC);
    }

    @Override
    public TermText describe() {
        return TermText.of("passive ").plus(TowerTerm.STATIC).plus(": every enemy its stones or its ")
                .plus(TowerTerm.ARC).plus(" damage carries a stack; at " + TermNumbers.percent(DISCHARGE_AT)
                        + " health or less it discharges " + TermNumbers.whole(this.dischargePoints)
                        + " magic damage per stack into itself, and after that every hit of this tower's on it discharges"
                        + " at once; ")
                .plus(ChargeRate.describe("discharges", TowerTerm.SPARK));
    }
}
