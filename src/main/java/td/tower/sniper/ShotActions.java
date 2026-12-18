package td.tower.sniper;

import td.enemy.EnemyMob;

/** What a mechanic may make the Sniper do beyond shaping its shot. */
interface ShotActions {

    /**
     * Kills {@code target} outright, credited to the Sniper, and tells whether it died. It is not a
     * hit: it never crits and spends no mark.
     */
    boolean execute(EnemyMob target);

    /**
     * Makes {@code target} Bleed for {@code ticks}: for every cell it walks, {@code sharePerCell} of what the shot that
     * just landed dealt it after its defences; the Bleed itself goes past armor and plating.
     */
    void bleed(EnemyMob target, float sharePerCell, int ticks);

    /** Exposes {@code target} for {@code ticks}: the Sniper's own share, refreshed rather than added to. */
    void expose(EnemyMob target, int ticks);

    /**
     * Sends the leg that just landed on from {@code from} to another enemy as {@code ricochet} allows, picked at random,
     * if there is one its shot has not struck yet and it has hopped fewer times than the most. The hop is a shot of its
     * own, with the stats the shot was fired with, for the ricochet's share of the leg before it: shaped for the enemy
     * it flies to, and settled and reported when it lands.
     */
    void ricochet(EnemyMob from, Ricochet ricochet);
}
