package td.tower.sniper;

/**
 * How a Sniper's shot hops on from the enemy it landed on: whether every landed leg hops or only one that crit, how far
 * the next enemy may stand, what share of the leg before each hop deals, and how many hops a shot makes at most.
 *
 * @param critsOnly  whether only a leg that crit hops on
 * @param reachCells how far from the struck enemy the next may stand, in cells
 * @param share      what a hop deals, a share of the leg before it
 * @param mostHops   the most hops one shot makes
 */
record Ricochet(boolean critsOnly, float reachCells, float share, int mostHops) {

    /** Every shot hops once. */
    static Ricochet always(float reachCells, float share) {
        return new Ricochet(false, reachCells, share, 1);
    }

    /** A crit hops, and a hop that crits hops on, up to {@code mostHops}. */
    static Ricochet onCrit(float reachCells, float share, int mostHops) {
        return new Ricochet(true, reachCells, share, mostHops);
    }

    /** Whether the leg that landed as {@code result} hops on, the cap aside. */
    boolean hopsAfter(ShotResult result) {
        return !this.critsOnly || result.critical();
    }
}
