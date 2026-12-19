package td.tower.burst;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;

import java.util.Optional;

/** Shockwave: once its Sparks are in, the Stormcaller discharges into every enemy in range. */
public final class ShockwaveMechanic implements BurstMechanic {

    private static final int COST = 4;
    private static final float POINTS = 30f;

    private final AbilityCharge charge = new AbilityCharge(Ability.of(TowerTerm.SHOCKWAVE, TowerTerm.SPARK, COST));

    @Override
    public Optional<AbilityCharge> ability() {
        return Optional.of(this.charge);
    }

    @Override
    public boolean cast(CastActions actions) {
        return actions.storm().shockwave(POINTS);
    }

    @Override
    public TermText describe() {
        return TermText.of("costs " + COST + " ").plus(TowerTerm.SPARK).plus("s: a ").plus(TowerTerm.SHOCKWAVE)
                .plus(" into every enemy in range for " + TermNumbers.number(POINTS) + " magic damage");
    }
}
