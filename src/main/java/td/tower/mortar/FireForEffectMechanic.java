package td.tower.mortar;

import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Fire for Effect: a Flare that lands calls extra Normal shells onto itself, fired one after another on top of the reload
 * under way, which goes on; the magazine keeps its own.
 */
public final class FireForEffectMechanic implements MortarMechanic {

    private final int calledShells;

    public FireForEffectMechanic(int calledShells) {
        this.calledShells = calledShells;
    }

    @Override
    public MortarSpec refineSpec(MortarSpec spec) {
        return spec.withLanding(spec.landing().withCalls(this.calledShells, BarrageMechanic.GAP_TICKS));
    }

    @Override
    public TermText describe() {
        return TermText.of("a ").plus(TowerTerm.FLARE).plus(" shell that lands calls " + this.calledShells
                + " extra Normal shells onto its flare, fired one after another while the reload under way goes on");
    }
}
