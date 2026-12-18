package td.tower.mortar;

import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Fire for Effect: a Flare that lands calls the front shells of the magazine onto itself, fired one after another with
 * no reload. A shell it calls calls nothing, so a called Flare never calls again.
 */
public final class FireForEffectMechanic implements MortarMechanic {

    public static final int CALLED_SHELLS = 3;
    /** Called shells leave as a Barrage's do. */
    static final int GAP_TICKS = BarrageMechanic.GAP_TICKS;

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        return spec.withLanding(spec.landing().withCalls(CALLED_SHELLS, GAP_TICKS));
    }

    @Override
    public TermText describe() {
        return TermText.of("a ").plus(TowerTerm.FLARE).plus(" shell that lands calls the next " + CALLED_SHELLS
                + " shells of its magazine onto its flare, fired one after another with no reload; a called shell calls nothing");
    }
}
