package td.tower;

import td.economy.EconomyLedger;
import td.economy.Refund;
import td.tower.upgrade.UpgradeNode;
import td.wave.WaveAnnouncer;
import td.wave.WaveClock;

import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * What was paid for a tower and for each node it owns, and in which break between waves: so what selling any of it
 * gives back. What was bought in the break still running is unused and sells back in full.
 */
final class TowerPurchases {

    private final EconomyLedger economy;
    private final WaveAnnouncer waves;
    // Bought and downgraded on the EDT, read wherever a refund is worked out.
    private final AtomicReference<PurchaseStamps> stamps;
    // Read on the EDT for the sell price; a load sets it to what the saved game paid.
    private volatile int paid;

    TowerPurchases(int paid, EconomyLedger economy, WaveAnnouncer waves) {
        this.paid = paid;
        this.economy = economy;
        this.waves = waves;
        this.stamps = new AtomicReference<>(PurchaseStamps.built(this.currentBreak()));
    }

    /**
     * What selling a tower bought for {@code paid} with {@code owned} gives back of what was paid: the share of what
     * {@code use} says has been used, and all of what has not.
     */
    static Refund shareOf(int paid, List<UpgradeNode> owned, TowerUse use) {
        int usedPaid = use.towerUsed() ? paid : 0;
        int unusedPaid = use.towerUsed() ? 0 : paid;
        for (UpgradeNode node : owned) {
            if (use.isUnused(node)) {
                unusedPaid += node.price();
            } else {
                usedPaid += node.price();
            }
        }
        return Refund.of(unusedPaid, usedPaid);
    }

    /** What the tower itself was bought for. */
    int paid() {
        return this.paid;
    }

    /** What of it has been used, and so what sells back in full. */
    TowerUse use() {
        return this.stamps.get().useAfter(this.waves.started());
    }

    /** What selling the tower with {@code owned} pays back now; nothing during free build. */
    Refund sellRefund(List<UpgradeNode> owned) {
        return this.economy.refundOf(shareOf(this.paid, owned, this.use()));
    }

    /** What giving up all of {@code owned} but {@code kept} pays back now: what selling would pay less afterwards. */
    Refund refundFor(List<UpgradeNode> owned, List<UpgradeNode> kept) {
        TowerUse now = this.use();
        return this.economy.refundOf(shareOf(this.paid, owned, now).minus(shareOf(this.paid, kept, now)));
    }

    /** {@code node} was just bought. */
    void bought(UpgradeNode node) {
        OptionalLong inBreak = this.currentBreak();
        this.stamps.updateAndGet(now -> now.withBought(node, inBreak));
    }

    /** {@code node} was just given up. */
    void removed(UpgradeNode node) {
        this.stamps.updateAndGet(now -> now.withRemoved(node));
    }

    /** {@code to} just took {@code from}'s place, bought when {@code from} was. */
    void switched(UpgradeNode from, UpgradeNode to) {
        this.stamps.updateAndGet(now -> now.withSwitched(from, to));
    }

    /** Takes up a saved game's {@code paid} and {@code use} for a tower rebuilt owning {@code owned}. */
    void restore(int paid, TowerUse use, List<UpgradeNode> owned) {
        this.stamps.set(PurchaseStamps.of(use, owned, this.waves.started()));
        this.paid = paid;
    }

    /** The break between waves now running, counted by the waves started; none while a wave is out. */
    private OptionalLong currentBreak() {
        WaveClock clock = this.waves.clock();
        return clock.out() ? OptionalLong.empty() : OptionalLong.of(clock.started());
    }
}
