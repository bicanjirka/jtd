package td.tower.aerie;

import td.tower.targeting.Reach;
import td.tower.targeting.Viewpoint;

/**
 * Whom the Aerie may hunt, whether its freezes set off a Release, how its nest draws, what its ice does around it,
 * the look it wears, whether it listens for the Alarm and what charges its spell: the base rules reshaped by each
 * mechanic it owns. Each {@code withX} is a copy.
 *
 * @param reach    the enemies it may launch at
 * @param releases whether every so many freezes set off a Release
 * @param feeds    whether each freeze takes time off the next load
 * @param brood    how the nest draws each new missile
 * @param ice      what its ice does to the enemies around it
 * @param look     the look its stones give it
 * @param alarm    how much faster the nest loads while an enemy is close to its exit; 0 without an Alarm
 * @param charge   what a freeze it lands and its Alarm put into its spell's bar
 */
record AerieSpec(Reach reach, boolean releases, boolean feeds, BroodSpec brood, IceRider ice, AerieLook look,
                 float alarm, SpellCharge charge) {

    /** The visible enemies in range, Frost missiles only and nothing more. */
    public static AerieSpec from(Viewpoint view) {
        return new AerieSpec(Reach.visible(view), false, false, BroodSpec.frostOnly(), IceRider.NONE, AerieLook.PLAIN,
                0f, SpellCharge.NONE);
    }

    public AerieSpec releasing() {
        return new AerieSpec(this.reach, true, this.feeds, this.brood, this.ice, this.look, this.alarm, this.charge);
    }

    public AerieSpec feeding() {
        return new AerieSpec(this.reach, this.releases, true, this.brood, this.ice, this.look, this.alarm, this.charge);
    }

    public AerieSpec withBrood(BroodSpec brood) {
        return new AerieSpec(this.reach, this.releases, this.feeds, brood, this.ice, this.look, this.alarm, this.charge);
    }

    public AerieSpec withIce(IceRider ice) {
        return new AerieSpec(this.reach, this.releases, this.feeds, this.brood, ice, this.look, this.alarm, this.charge);
    }

    /** Wearing {@code stone}'s look, unless it wears a later one already. */
    public AerieSpec wearing(AerieLook stone) {
        return new AerieSpec(this.reach, this.releases, this.feeds, this.brood, this.ice, this.look.laterOf(stone),
                this.alarm, this.charge);
    }

    /** Its nest loading {@code faster} while an enemy is close to its exit. */
    public AerieSpec withAlarm(float faster) {
        return new AerieSpec(this.reach, this.releases, this.feeds, this.brood, this.ice, this.look, faster, this.charge);
    }

    /** Its spell charged by a unit for every {@code freezes} freezes it lands. */
    AerieSpec chargedPer(int freezes) {
        return new AerieSpec(this.reach, this.releases, this.feeds, this.brood, this.ice, this.look, this.alarm,
                SpellCharge.unitPer(freezes));
    }
}
