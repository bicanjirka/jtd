package td.tower;

import td.wave.WaveAnnouncer;

import java.util.function.IntSupplier;

/**
 * Where a tower's damage and kills are kept: the game loop credits each hit, and any thread reads the account as one
 * value.
 */
final class TowerAccounting {

    private final WaveAnnouncer waves;
    private final IntSupplier tick;
    private volatile TowerAccount account = TowerAccount.none();

    /** @param tick the tick of the tower's latest turn, which stamps what it deals */
    TowerAccounting(WaveAnnouncer waves, IntSupplier tick) {
        this.waves = waves;
        this.tick = tick;
    }

    /** The account as the last hit left it. */
    TowerAccount now() {
        return this.account;
    }

    /** Credits a hit of {@code credited} that may have {@code killed}, in the wave now out. Game loop only. */
    void credit(long credited, boolean killed) {
        TowerAccount before = this.account;
        TowerAccount after = before.hit(credited, killed, this.waves.started(), this.tick.getAsInt());
        if (after != before) {
            this.account = after;
        }
    }

    /** Takes up a saved game's totals in place of its own. */
    void restore(long damageDealt, int kills) {
        this.account = this.account.withTotals(damageDealt, kills);
    }
}
