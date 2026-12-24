package td.ui.render;

/** What a Sniper's bullet is, which is how it is drawn; a ricochet is drawn as the bullet that made it. */
public enum BulletRound {
    /** A plain shot: a slim needle in the Sniper's green. */
    PLAIN(2.4),
    /** The Fourth Shot: a broad, heavy red slug. */
    FOURTH_SHOT(3.6),
    /** Hollow Point: an orange slug burst open, its streak torn. */
    HOLLOW_POINT(3.6),
    /** Silver Round: a slim silver star. */
    SILVER_ROUND(3.6),
    /** Snap Shot: two cyan arrowheads. */
    SNAP_SHOT(3),
    /** Long Shot: a long pale blue spear at the tip of its shock wake. */
    LONG_SHOT(5.4);

    private final double streakTicks;

    BulletRound(double streakTicks) {
        this.streakTicks = streakTicks;
    }

    /** How many ticks a place of its streak lasts from when the bullet passed it. */
    public double streakTicks() {
        return this.streakTicks;
    }
}
