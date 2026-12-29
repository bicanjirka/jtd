package td.tower.burst;

import td.term.TermText;
import td.tower.TowerTerm;

/** Every bar of the tower starts a round full. */
public final class FullBarsMechanic implements BurstMechanic {

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withBarsStartingFull();
    }

    @Override
    public TermText describe() {
        return TermText.of("every bar of ").plus(TowerTerm.SPARK).plus("s or ").plus(TowerTerm.SOUL)
                .plus("s starts a round full instead of with one unit");
    }
}
