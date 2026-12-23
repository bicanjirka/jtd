package td.tower.sniper;

import td.term.TermText;
import td.tower.TowerTerm;
import td.tower.ability.Ability;
import td.tower.ability.AbilityCharge;

import java.util.Optional;

/** Snap Shot: once its Patience is in, the Sniper shoots the first enemy in range that starts a cast, and breaks it. */
final class SnapShotMechanic implements SniperMechanic {

    private final int cost;
    private final AbilityCharge charge;

    /** Costs {@code cost} whole units of its bar. */
    SnapShotMechanic(int cost) {
        this.cost = cost;
        this.charge = new AbilityCharge(Ability.of(TowerTerm.SNAP_SHOT, TowerTerm.PATIENCE, cost));
    }

    @Override
    public Optional<AbilityCharge> ability() {
        return Optional.of(this.charge);
    }

    @Override
    public boolean cast(SniperCasts casts) {
        return casts.snapShot();
    }

    @Override
    public TermText describe() {
        return TermText.of("costs " + this.cost + " ").plus(TowerTerm.PATIENCE)
                .plus(": a shot outside the reload at the first enemy in range that starts a cast; sure to crit, it breaks "
                        + "the cast, and no two Snipers spend one on the same cast");
    }
}
