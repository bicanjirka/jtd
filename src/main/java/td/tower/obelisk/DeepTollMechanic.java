package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermText;

/** Deep Toll: the stone's field and shadow build Toll as deep as Toll goes. */
final class DeepTollMechanic implements ObeliskMechanic {

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withTollCap(ObeliskSpec.deepestToll());
    }

    @Override
    public TermText describe() {
        return TermText.of("the stone's field and shadow build ").plus(EffectKind.TOLL)
                .plus(" to " + ObeliskSpec.deepestToll() + ", from " + ObeliskSpec.TOLL_CAP);
    }
}
