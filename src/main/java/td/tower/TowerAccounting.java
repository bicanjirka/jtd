package td.tower;

import td.damage.Delivery;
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
    // Read alone, by a tower that counts what others landed since it last looked, so not part of the account.
    private volatile int hitsLanded;

    /** @param tick the tick of the tower's latest turn, which stamps what it deals */
    TowerAccounting(WaveAnnouncer waves, IntSupplier tick) {
        this.waves = waves;
        this.tick = tick;
    }

    /** The account as the last hit left it. */
    TowerAccount now() {
        return this.account;
    }

    /** How many hits it has landed since it was built: attacks, never what ticks. */
    int hitsLanded() {
        return this.hitsLanded;
    }

    /**
     * Credits {@code credited}, dealt by {@code delivery}, that may have {@code killed}, in the wave now out. Game loop
     * only.
     */
    void credit(long credited, boolean killed, Delivery delivery) {
        if (delivery == Delivery.HIT) {
            this.hitsLanded++;
        }
        TowerAccount before = this.account;
        TowerAccount after = before.hit(credited, killed, this.waves.started(), this.tick.getAsInt());
        this.publish(before, delivery == Delivery.HIT ? after.withBests(after.bests().afterHit(credited)) : after);
    }

    /** One blast dealt {@code dealt} across {@code caught} enemies, each hit of it credited already. Game loop only. */
    void noteBlast(long dealt, int caught) {
        TowerAccount before = this.account;
        this.publish(before, before.withBests(before.bests().afterBlast(dealt, caught)));
    }

    private void publish(TowerAccount before, TowerAccount after) {
        if (after != before) {
            this.account = after;
        }
    }

    /** Takes up a saved game's totals in place of its own. */
    void restore(long damageDealt, int kills, TowerBests bests) {
        this.account = this.account.withTotals(damageDealt, kills, bests);
    }
}
