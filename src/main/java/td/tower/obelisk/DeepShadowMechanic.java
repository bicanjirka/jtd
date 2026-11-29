package td.tower.obelisk;

import td.term.TermText;
import td.tower.TowerTerm;

/** Deep Shadow: the shadow's hit is Shadow damage. */
final class DeepShadowMechanic implements ObeliskMechanic {

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withSundial(spec.sundial().asShadow());
    }

    @Override
    public TermText describe() {
        return TermText.of("the ").plus(TowerTerm.SUNDIAL).plus("'s hit is ").plus(TowerTerm.SHADOW).plus(" damage");
    }
}
