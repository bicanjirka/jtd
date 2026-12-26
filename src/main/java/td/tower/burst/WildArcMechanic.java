package td.tower.burst;

import td.term.TermText;
import td.tower.TowerTerm;

/** Wild Arc: the Arc may jump back to an enemy it already hit. */
public final class WildArcMechanic implements BurstMechanic {

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withArc(spec.arc().revisiting());
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.ARC).plus(" may jump to an enemy it already hit, and strikes one that stands alone with every jump");
    }
}
