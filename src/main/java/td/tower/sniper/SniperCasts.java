package td.tower.sniper;

/**
 * What a spell may make the Sniper do. Each answers whether its shot fired, and only a shot that fired pays the
 * spell's cost.
 */
interface SniperCasts {

    /**
     * A Snap Shot, outside the reload, at the enemy in reach it would pick first among those that wind up a cast no
     * shot has claimed: it claims the cast, so no other Sniper spends one on it while the shot flies. Whether it fired.
     */
    boolean snapShot();

    /**
     * Takes aim as {@code shot} says at the healthiest enemy in sight anywhere, or goes on aiming, and fires once the
     * aim is long enough. Whether it fired: an aim that breaks fires nothing.
     */
    boolean longShot(LongShot shot);
}
