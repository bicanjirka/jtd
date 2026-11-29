package td.tower.burst;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;

/** Reckoning: Doom returns more of the damage. */
final class ReckoningMechanic implements BurstMechanic {

    private static final float SHARE = 1.0f;

    @Override
    public BurstSpec refineSpec(BurstSpec spec) {
        return spec.withHexes(spec.hexes().withDoomShareAtLeast(SHARE));
    }

    @Override
    public TermText describe() {
        return TermText.of(EffectKind.DOOM).plus(" returns " + TermNumbers.percent(SHARE) + " of the damage, up from "
                + TermNumbers.percent(HexSpec.DOOM_SHARE));
    }
}
