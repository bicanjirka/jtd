package td.tower.scorcher;

/**
 * How a captive Unchained breaks loose: whether it hovers over a crowd or flies a line through it, whether it stops
 * whom it reaches with a Daze or a Freeze, and what its cast costs. Everything else it pours is the tower's own fire.
 */
public enum Breakout {
    /** The Daemon's head, over the crowd. */
    HEAD(true, false, Breakout.DAEMON_COST),
    /** The Dragon, across the board through the tower and the crowd. */
    DRAGON(false, false, Breakout.DRAGON_COST),
    /** The Yeti, over the crowd. */
    YETI(true, true, Breakout.YETI_COST);

    private static final int DAEMON_COST = 5;
    private static final int DRAGON_COST = 3;
    private static final int YETI_COST = 5;

    private final boolean hovers;
    private final boolean freezes;
    private final int cost;

    Breakout(boolean hovers, boolean freezes, int cost) {
        this.hovers = hovers;
        this.freezes = freezes;
        this.cost = cost;
    }

    /** What a cast that breaks it loose costs, in whole units of the bar. */
    public int cost() {
        return this.cost;
    }

    /** Whether it stays over one spot; otherwise it flies a line across the board. */
    public boolean hovers() {
        return this.hovers;
    }

    /** Whether it stops whom it reaches with a Freeze; otherwise with a Daze. */
    public boolean freezes() {
        return this.freezes;
    }
}
