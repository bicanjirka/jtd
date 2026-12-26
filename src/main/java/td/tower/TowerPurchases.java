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
 * gives back. What was bought in the break still running is unused and sells back in full, as everything does while the
 * ledger's refunds are in full.
 */
final class TowerPurchases {

    private final int paid;
    private final EconomyLedger economy;
    private final WaveAnnouncer waves;
    // Bought and downgraded on the EDT, read wherever a refund is worked out.
    private final AtomicReference<PurchaseStamps> stamps;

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
        int unusedPaid = (use.towerUsed() ? 0 : paid)
                + owned.stream().filter(use::isUnused).mapToInt(UpgradeNode::price).sum();
        return Refund.of(unusedPaid, costOf(paid, owned) - unusedPaid);
    }

    /** What was paid in all for a tower bought for {@code paid} that owns {@code owned}. */
    private static int costOf(int paid, List<UpgradeNode> owned) {
        return paid + owned.stream().mapToInt(UpgradeNode::price).sum();
    }

    /** What the tower itself was bought for. */
    int paid() {
        return this.paid;
    }

    /** What was paid in all for the tower with {@code owned}: what is shared out when it is sold. */
    int cost(List<UpgradeNode> owned) {
        return costOf(this.paid, owned);
    }

    /** What of it has been used, and so what sells back in full. */
    TowerUse use() {
        return this.stamps.get().useAfter(this.waves.started());
    }

    /** What selling the tower with {@code owned} pays back now; nothing during free build. */
    Refund sellRefund(List<UpgradeNode> owned) {
        return this.economy.refundOf(shareOf(this.paid, owned, this.refundedUse()));
    }

    /** What giving up all of {@code owned} but {@code kept} pays back now: what selling would pay less afterwards. */
    Refund refundFor(List<UpgradeNode> owned, List<UpgradeNode> kept) {
        TowerUse now = this.refundedUse();
        return this.economy.refundOf(shareOf(this.paid, owned, now).minus(shareOf(this.paid, kept, now)));
    }

    /** What a refund goes by: what has been used, or nothing of it while refunds are in full. */
    private TowerUse refundedUse() {
        return this.economy.refundsInFull() ? TowerUse.unused() : this.use();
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

    /** Takes up a saved game's {@code use} for a tower rebuilt owning {@code owned}. */
    void restore(TowerUse use, List<UpgradeNode> owned) {
        this.stamps.set(PurchaseStamps.of(use, owned, this.waves.started()));
    }

    /** The break between waves now running, counted by the waves started; none while a wave is out. */
    private OptionalLong currentBreak() {
        WaveClock clock = this.waves.clock();
        return clock.out() ? OptionalLong.empty() : OptionalLong.of(clock.started());
    }
}
