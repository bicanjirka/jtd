package td.tower.scorcher;

/** How a captive Unchained breaks loose, and what its cast costs. What it pours is the tower's own fire. */
public enum Breakout {
    /** The Daemon's head, hunting from prey to prey. */
    HEAD(Breakout.DAEMON_COST),
    /** The Dragon, across the board through the tower and the crowd. */
    DRAGON(Breakout.DRAGON_COST),
    /** The Yeti, in a storm over the crowd. */
    YETI(Breakout.YETI_COST);

    private static final int DAEMON_COST = 5;
    private static final int DRAGON_COST = 3;
    private static final int YETI_COST = 5;

    private final int cost;

    Breakout(int cost) {
        this.cost = cost;
    }

    /** What a cast that breaks it loose costs, in whole units of the bar. */
    public int cost() {
        return this.cost;
    }
}
