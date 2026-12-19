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
                .plus(" a turn of its own however many stones there are; an enemy that is ").plus(EffectKind.REVEALED)
                .plus(" takes " + REVEALED_TOLL + " instead: each counts toward the rune, but it keeps only as many as the"
                        + " stone builds. Only the effect counts: an enemy a ").plus(EffectKind.BURN)
                .plus(" lets towers see takes one");
    }
}
