package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermText;

/** Ward: an enemy in the field is Silenced while inside. */
final class WardMechanic implements ObeliskMechanic {

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withSilence();
    }

    @Override
    public TermText describe() {
        return TermText.of("an enemy in the field has ").plus(EffectKind.SILENCED).plus(" while inside");
    }
}
