package td.tower.beacon;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** Steady Light: Tier II's own node. The light lets half of what it let through reach a Lit tower. */
final class SteadyLightMechanic implements BeaconMechanic {

    private static final float FACTOR = 0.5f;

    @Override
    public LightSpec refineSpec(LightSpec spec) {
        return spec.withJamTakenTimes(FACTOR);
    }

    @Override
    public TermText describe() {
        float lit = LanternMechanic.JAM_TAKEN;
        return TermText.of("Steady Light: a ").plus(TowerTerm.LIT).plus(" tower takes " + TermNumbers.percent(lit * FACTOR)
                + " of the jam and the blinding, not " + TermNumbers.percent(lit) + ": the light lets through only "
                + TermNumbers.percent(FACTOR) + " of what reached the tower before");
    }
}
