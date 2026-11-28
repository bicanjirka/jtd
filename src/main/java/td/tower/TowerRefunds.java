package td.tower;

import td.economy.Refund;
import td.tower.upgrade.UpgradeRemoval;
import td.tower.upgrade.UpgradeSwitch;

/** What a tower pays back: sold whole, or for the nodes a downgrade or a switch takes away. */
public interface TowerRefunds {
    /** What selling it pays back now. */
    Refund sellRefund();

    /** What selling it pays back now, in all. */
    default int getSellPrice() {
        return this.sellRefund().total();
    }

    /** What of it has been used, and so what sells back in full. */
    TowerUse use();

    /**
     * What a downgrade that takes {@code removal} away gives back: what selling would pay less, so that
     * downgrading and then selling pays what selling would have.
     */
    Refund refundFor(UpgradeRemoval removal);

    /** What switching to {@code member} gives back: what selling the upgrades it sells would pay. */
    Refund refundFor(UpgradeSwitch change);
}
