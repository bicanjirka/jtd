package td.tower;

/**
 * Where a tower's damage and kills are kept: the game loop credits each hit, and any thread reads the account as one
 * value.
 */
final class TowerAccounting {

    private volatile TowerAccount account = TowerAccount.none();

    /** The account as the last hit left it. */
    TowerAccount now() {
        return this.account;
    }

    /** Credits a hit of {@code credited} in {@code wave} at {@code tick} that may have {@code killed}. Game loop only. */
    void credit(long credited, boolean killed, long wave, int tick) {
        this.account = this.account.hit(credited, killed, wave, tick);
    }

    /** Takes up a saved game's totals in place of its own. */
    void restore(long damageDealt, int kills) {
        this.account = this.account.withTotals(damageDealt, kills);
    }
}
