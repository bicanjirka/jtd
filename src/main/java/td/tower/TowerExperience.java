package td.tower;

import td.world.PlaytestRules;

/**
 * One tower's experience: the XP it earned from the bounty of every enemy it reached. XP only climbs. The game loop
 * records; any thread reads it.
 */
public final class TowerExperience {

    private final PlaytestRules rules;
    private volatile int xp;

    TowerExperience(PlaytestRules rules) {
        this.rules = rules;
    }

    public int xp() {
        return this.xp;
    }

    /** The XP that decides which tiers' own nodes it holds: what it earned, or past every gate while playtesting grants them all. */
    public int tierXp() {
        return this.rules.tiersGranted() ? Integer.MAX_VALUE : this.xp;
    }

    /** Adds {@code amount} XP; only the game loop earns, so the read and the write never race. */
    void earn(int amount) {
        this.xp = this.xp + amount;
    }

    /** Replaces the XP with a saved game's. */
    void restore(int xp) {
        this.xp = xp;
    }
}
