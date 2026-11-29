package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermText;

/** Deep Toll: this field builds Toll as deep as Toll goes. */
final class DeepTollMechanic implements ObeliskMechanic {

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withTollCap(ObeliskSpec.deepestToll());
    }

    @Override
    public TermText describe() {
        return TermText.of("this field builds ").plus(EffectKind.TOLL)
                .plus(" to " + ObeliskSpec.deepestToll() + ", from " + ObeliskSpec.TOLL_CAP);
    }
}
