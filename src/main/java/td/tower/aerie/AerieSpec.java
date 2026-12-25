package td.tower.aerie;

import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;

/**
 * Whom the Aerie may hunt, whether its freezes set off a Release, how its nest draws, what its ice does around it,
 * the look it wears and whether it listens for the Alarm: the base rules reshaped by each mechanic it owns. Each
 * {@code withX} is a copy.
 *
 * @param reach    the enemies it may launch at
 * @param releases whether every so many freezes set off a Release
 * @param feeds    whether each freeze takes time off the next load
 * @param brood    how the nest draws each new missile
 * @param ice      what its ice does to the enemies around it
 * @param look     the look its stones give it
 * @param alarm    how much faster the nest loads while an enemy is close to its exit; 0 without an Alarm
 */
record AerieSpec(Reach reach, boolean releases, boolean feeds, BroodSpec brood, IceRider ice, AerieLook look,
                 float alarm) {

    /** The visible enemies in range, Frost missiles only and nothing more. */
    public static AerieSpec from(Viewpoint view) {
        return new AerieSpec(Reach.visible(view), false, false, BroodSpec.frostOnly(), IceRider.NONE, AerieLook.PLAIN,
                0f);
    }

    public AerieSpec releasing() {
        return new AerieSpec(this.reach, true, this.feeds, this.brood, this.ice, this.look, this.alarm);
    }

    public AerieSpec feeding() {
        return new AerieSpec(this.reach, this.releases, true, this.brood, this.ice, this.look, this.alarm);
    }

    public AerieSpec withBrood(BroodSpec brood) {
        return new AerieSpec(this.reach, this.releases, this.feeds, brood, this.ice, this.look, this.alarm);
    }

    public AerieSpec withIce(IceRider ice) {
        return new AerieSpec(this.reach, this.releases, this.feeds, this.brood, ice, this.look, this.alarm);
    }

    /** Wearing {@code stone}'s look, unless it wears a later one already. */
    public AerieSpec wearing(AerieLook stone) {
        return new AerieSpec(this.reach, this.releases, this.feeds, this.brood, this.ice, this.look.laterOf(stone),
                this.alarm);
    }

    /** Its nest loading {@code faster} while an enemy is close to its exit. */
    public AerieSpec withAlarm(float faster) {
        return new AerieSpec(this.reach, this.releases, this.feeds, this.brood, this.ice, this.look, faster);
    }
}
