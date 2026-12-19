package td.tower.burst;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;

/** Reckoning: Doom returns more of the damage. */
public final class ReckoningMechanic implements BurstMechanic {

    private final float share;

    /** Doom returns {@code share} of the damage. */
    public ReckoningMechanic(float share) {
        this.share = share;
    }

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withHexes(spec.hexes().withDoomShareAtLeast(this.share));
    }

    @Override
    public TermText describe() {
        return TermText.of(EffectKind.DOOM).plus(" returns " + TermNumbers.percent(this.share) + " of the damage, up from "
                + TermNumbers.percent(HexSpec.DOOM_SHARE));
    }
}
