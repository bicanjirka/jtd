package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Moon Shadow: a second shadow turns opposite the Sundial's and hits as it does, with a Toll a turn of its own; an
 * enemy that carries Revealed takes more Toll from it.
 */
final class MoonShadowMechanic implements ObeliskMechanic {

    private static final int REVEALED_TOLL = 5;

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withMoon(MoonSpec.rising(REVEALED_TOLL));
    }

    @Override
    public TermText describe() {
        return TermText.of("a second shadow turns opposite the ").plus(TowerTerm.SUNDIAL)
                .plus("'s and hits as it does, with a stack of ").plus(EffectKind.TOLL)
                .plus(" a turn of its own, or " + REVEALED_TOLL + " for an enemy with ").plus(EffectKind.REVEALED)
                .plus("; a ").plus(EffectKind.BURN).plus(" lets towers see it but is no ").plus(EffectKind.REVEALED)
                .plus("; each stack counts toward the rune");
    }
}
