package td.tower.burst;

import td.term.TermText;
import td.tower.TowerTerm;

/** Chain Lightning: the Arc jumps more times. */
final class ChainLightningMechanic implements BurstMechanic {

    private static final int MORE_JUMPS = 8;

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withArc(spec.arc().withMoreJumps(MORE_JUMPS));
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.ARC).plus(" jumps " + MORE_JUMPS + " more times");
    }
}
