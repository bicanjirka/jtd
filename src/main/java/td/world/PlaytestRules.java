package td.world;

/**
 * Rule switches for playtesting, flipped by the dev panel and the headless balance tools. Off by
 * default, but for the one that keeps the spells in the towers' hands; nothing in normal play turns one on.
 */
public final class PlaytestRules {

    /** Whether towers cast their players' spells themselves in a game just started, as the dev panel first shows. */
    public static final boolean SPELLS_CAST_THEMSELVES_AT_START = false;

    /** The enemy health of a normal game. */
    public static final int FULL_HEALTH_PERCENT = 100;

    private volatile boolean upgradeGatesIgnored;
    private volatile boolean tiersGranted;
    private volatile boolean livesUnlimited;
    private volatile int enemyHealthPercent = FULL_HEALTH_PERCENT;
    private volatile boolean spellsWithoutCooldown;
    private volatile boolean spellsCastThemselves = SPELLS_CAST_THEMSELVES_AT_START;

    /** Whether a tower may buy an offered node without its XP or gate condition. */
    public boolean upgradeGatesIgnored() {
        return this.upgradeGatesIgnored;
    }

    public void setUpgradeGatesIgnored(boolean ignored) {
        this.upgradeGatesIgnored = ignored;
    }

    /**
     * Whether every tower holds what its tiers give for free, whatever its XP. Apart from {@link #upgradeGatesIgnored}:
     * the balance tools waive the gates to buy any node, and measure a tower with only the tiers its XP opens.
     */
    public boolean tiersGranted() {
        return this.tiersGranted;
    }

    /** A tower takes the change up the next time it earns, or on its next turn. */
    public void setTiersGranted(boolean granted) {
        this.tiersGranted = granted;
    }

    /**
     * Whether every tower casts its player's spell itself, where its own targeting would, as soon as a charge is ready:
     * how the balance tools play the spells, with no player to cast them.
     */
    public boolean spellsCastThemselves() {
        return this.spellsCastThemselves;
    }

    public void setSpellsCastThemselves(boolean themselves) {
        this.spellsCastThemselves = themselves;
    }

    /** Whether every tower's player spell is ready again at once, whatever its cooldown, with or without enemies out. */
    public boolean spellsWithoutCooldown() {
        return this.spellsWithoutCooldown;
    }

    public void setSpellsWithoutCooldown(boolean without) {
        this.spellsWithoutCooldown = without;
    }

    /** Whether a leak takes no lives. It still costs its score. */
    public boolean livesUnlimited() {
        return this.livesUnlimited;
    }

    public void setLivesUnlimited(boolean unlimited) {
        this.livesUnlimited = unlimited;
    }

    /** Every enemy's health as a share of what it is authored with, spawns included; 1 normally. */
    public float enemyHealthScale() {
        return this.enemyHealthPercent / (float) FULL_HEALTH_PERCENT;
    }

    /** {@link #enemyHealthScale} in percent. */
    public int enemyHealthPercent() {
        return this.enemyHealthPercent;
    }

    /** Enemies built from now on get {@code percent} of their authored health. */
    public void setEnemyHealthPercent(int percent) {
        if (percent <= 0) {
            throw new IllegalArgumentException("Enemy health percent must be positive: " + percent);
        }
        this.enemyHealthPercent = percent;
    }
}
