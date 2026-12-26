package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

/** Hush: an enemy in the field is Silenced while inside, and a moment after it leaves. */
final class HushMechanic implements ObeliskMechanic {

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withSilence();
    }

    @Override
    public TermText describe() {
        return TermText.of("an enemy in the field has ").plus(EffectKind.SILENCED).plus(" while inside and "
                + TermNumbers.seconds(ObeliskSpec.LINGER_TICKS / TickRate.TICKS_PER_SECOND) + " after it leaves");
    }
}
