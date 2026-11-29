package td.balance;

import td.tower.TowerFactory;
import td.util.ThreadConfined;

import java.util.EnumMap;
import java.util.Map;

/**
 * Adds up what one round of a play cost, earned and faced. What the player spends counts from the end of the round
 * before, so purchases between rounds go to the round they were made for; the rest counts from the round's start.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class RoundTally {

    private final Map<TowerFactory.Type, Long> damage = new EnumMap<>(TowerFactory.Type.class);

    private int creditsAtStart;
    private int livesAtStart;
    private int earned;
    private int spentOnTowers;
    private int spentOnUpgrades;
    private int wanted;
    private long healthIn;
    private int leaked;
    private double closest;

    void started(int credits, int lives) {
        this.creditsAtStart = credits;
        this.livesAtStart = lives;
        this.earned = 0;
        this.healthIn = 0;
        this.leaked = 0;
        this.closest = 0;
        this.damage.clear();
    }

    /** What a player did, and what it cost; a sale costs a negative amount. */
    void spent(PlayerAction action, int cost) {
        switch (action) {
            case PlayerAction.Upgrade ignored -> this.spentOnUpgrades += cost;
            case PlayerAction.Build ignored -> this.spentOnTowers += cost;
            case PlayerAction.Sell ignored -> this.spentOnTowers += cost;
        }
    }

    /** The price of the purchase the player would make next if it could; it stands until the player says again. */
    void wants(int price) {
        this.wanted = price;
    }

    void entered(int maxHealth) {
        this.healthIn += maxHealth;
    }

    /** An enemy's walk ended {@code progress} of the way along its path. */
    void ended(double progress) {
        this.closest = Math.max(this.closest, progress);
    }

    void earned(int bounty) {
        this.earned += bounty;
    }

    void leaked(int lives) {
        this.leaked += lives;
    }

    void dealt(TowerFactory.Type type, long amount) {
        this.damage.merge(type, amount, Long::sum);
    }

    /** The round closed with {@code livesNow} left; what was spent starts again from nothing. */
    PlayRecord.Round close(int number, int ticks, int livesNow, int clearBonus) {
        int livesLost = Math.max(0, this.livesAtStart - livesNow);
        PlayRecord.RoundEconomy economy = new PlayRecord.RoundEconomy(this.creditsAtStart,
                new PlayRecord.Income(this.earned, clearBonus),
                new PlayRecord.Spending(this.spentOnTowers, this.spentOnUpgrades, this.wanted), livesLost);
        PlayRecord.RoundPressure pressure = new PlayRecord.RoundPressure(this.healthIn, this.leaked, this.closest,
                this.damage);
        this.spentOnTowers = 0;
        this.spentOnUpgrades = 0;
        return new PlayRecord.Round(number, ticks, economy, pressure);
    }
}
