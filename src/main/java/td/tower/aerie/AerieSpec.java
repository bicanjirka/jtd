package td.tower.aerie;

import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;

/**
 * Whom the Aerie may hunt, whether its freezes set off a Release, how its nest draws and what its ice does around it: the base rules
 * reshaped by each mechanic it owns. Each {@code withX} is a copy.
 *
 * @param reach   the enemies it may launch at
 * @param releases whether every so many freezes set off a Release
 * @param feeds   whether each freeze takes time off the next load
 * @param brood   how the nest draws each new missile
 * @param ice     what its ice does to the enemies around it
 */
record AerieSpec(Reach reach, boolean releases, boolean feeds, BroodSpec brood, IceRider ice) {

    /** The visible enemies in range, Frost missiles only and nothing more. */
    public static AerieSpec from(Viewpoint view) {
        return new AerieSpec(Reach.visible(view), false, false, BroodSpec.frostOnly(), IceRider.NONE);
    }

    public AerieSpec releasing() {
        return new AerieSpec(this.reach, true, this.feeds, this.brood, this.ice);
    }

    public AerieSpec feeding() {
        return new AerieSpec(this.reach, this.releases, true, this.brood, this.ice);
    }

    public AerieSpec withBrood(BroodSpec brood) {
        return new AerieSpec(this.reach, this.releases, this.feeds, brood, this.ice);
    }

    public AerieSpec withIce(IceRider ice) {
        return new AerieSpec(this.reach, this.releases, this.feeds, this.brood, ice);
    }
}
