package td.tower.scorcher;

/** How a captive Unchained breaks loose, and how long its spell's cooldown is. What it pours is the tower's own fire. */
public enum Breakout {
    /** The Daemon, hunting from prey to prey. */
    DAEMON(Breakout.DAEMON_COOLDOWN_SECONDS),
    /** The Dragon, across the board through the tower and the crowd. */
    DRAGON(Breakout.DRAGON_COOLDOWN_SECONDS),
    /** The Yeti, in a storm over the crowd. */
    YETI(Breakout.YETI_COOLDOWN_SECONDS);

    private static final float DAEMON_COOLDOWN_SECONDS = 30f;
    private static final float DRAGON_COOLDOWN_SECONDS = 25f;
    private static final float YETI_COOLDOWN_SECONDS = 30f;

    private final float cooldownSeconds;

    Breakout(float cooldownSeconds) {
        this.cooldownSeconds = cooldownSeconds;
    }

    /** How long the cooldown of the spell that breaks it loose is. */
    float cooldownSeconds() {
        return this.cooldownSeconds;
    }
}
