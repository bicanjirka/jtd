package td.tower.aerie;

import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;

/**
 * Whom the Aerie may hunt, what its freezes set off, how its nest draws and what its ice does around it: the base rules
 * reshaped by each mechanic it owns. Each {@code withX} is a copy.
 *
 * @param reach   the enemies it may launch at
 * @param release what every so many freezes set off
 * @param feeds   whether each freeze takes time off the next load
 * @param brood   how the nest draws each new missile
 * @param ice     what its ice does to the enemies around it
 */
record AerieSpec(Reach reach, Release release, boolean feeds, BroodSpec brood, IceRider ice) {

    /** The visible enemies in range, Frost missiles only and nothing more. */
    public static AerieSpec from(Viewpoint view) {
        return new AerieSpec(Reach.visible(view), Release.NONE, false, BroodSpec.frostOnly(), IceRider.NONE);
    }

    public AerieSpec withRelease(Release release) {
        return new AerieSpec(this.reach, release, this.feeds, this.brood, this.ice);
    }

    public AerieSpec feeding() {
        return new AerieSpec(this.reach, this.release, true, this.brood, this.ice);
    }

    public AerieSpec withBrood(BroodSpec brood) {
        return new AerieSpec(this.reach, this.release, this.feeds, brood, this.ice);
    }

    public AerieSpec withIce(IceRider ice) {
        return new AerieSpec(this.reach, this.release, this.feeds, this.brood, ice);
    }
}
