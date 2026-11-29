package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** High Voltage: the Arc's jumps hit harder. */
final class HighVoltageMechanic implements BurstMechanic {

    private static final float POINTS = 14f;

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withArc(spec.arc().withPointsAtLeast(POINTS));
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.ARC).plus("'s jumps deal " + TermNumbers.number(POINTS) + " magic damage, up from "
                + TermNumbers.number(ArcSpec.POINTS));
    }
}
