package td.tower.sniper;

import td.term.TermText;
import td.tower.TowerTerm;

/** Pursuit: a target that walks out of range alive and in sight is shot at a few more times before any other. */
final class PursuitMechanic implements SniperMechanic {

    private final int shots;

    /** Fires {@code shots} more shots after a target that walked out of range. */
    PursuitMechanic(int shots) {
        this.shots = shots;
    }

    @Override
    public int pursuitShots() {
        return this.shots;
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.PURSUIT).plus(": a target that walks out of range alive and in sight is shot at "
                + this.shots + " more times, at the normal reload, before any other target");
    }
}
