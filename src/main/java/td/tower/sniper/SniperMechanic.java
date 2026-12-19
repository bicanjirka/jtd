package td.tower.sniper;

import td.enemy.EnemyMob;
import td.tower.upgrade.Mechanic;


/**
 * What one owned node does to the Sniper. A mechanic may reshape a shot before it is fired, change how it counts
 * once it has landed, react to that outcome, and pursue a target that left; the spell it casts is in
 * {@link SniperSpellMechanic} and what the rifle shows of it in {@link SniperTellMechanic}, each taken alone by the one
 * part that asks it. Every hook does nothing by default, so a mechanic implements only its own.
 */
public interface SniperMechanic extends Mechanic, SniperSpellMechanic, SniperTellMechanic {

    /** Reshapes the shot about to be fired at {@code target}; every hop of it carries its share of what this shaped. */
    default SniperShot shape(SniperShot shot, EnemyMob target) {
        return shot;
    }

    /** May change what the shot counts as, for the mechanics that follow. */
    default ShotResult settle(ShotResult result, ShotActions actions) {
        return result;
    }

    default void react(ShotResult result, ShotActions actions) {
    }

    /** How many more shots it has its Sniper fire after a target that walked out of range; 0 for one that pursues none. */
    default int pursuitShots() {
        return 0;
    }

}
