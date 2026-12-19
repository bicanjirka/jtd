package td.tower.burst;

import td.term.TermText;

/** Every spell bar of the tower starts a wave full. */
public final class FullBarsMechanic implements BurstMechanic {

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withBarsStartingFull();
    }

    @Override
    public TermText describe() {
        return TermText.of("every spell bar starts a wave full instead of with one unit");
    }
}
