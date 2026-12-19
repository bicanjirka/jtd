package td.tower;

import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;

import java.util.List;

/** How a tower's nodes are bought, sold back and switched: each a check-and-act whose result is all there is to see. */
public interface UpgradeBuyer {
    /**
     * Pays for {@code node} and adds it to the owned nodes. Returns {@code false} with no
     * effect if the tree does not offer it or it is unaffordable. It checks and charges in one call, so don't check
     * affordability first.
     */
    boolean buyUpgrade(UpgradeNode node);

    /**
     * Buys {@code target} with every node it needs first ({@link UpgradeTree#planPath}), paying the total
     * in one charge. Returns {@code false} with no effect if any step is blocked or the total is
     * unaffordable.
     */
    boolean buyPath(UpgradeNode target);

    /**
     * Buys each of {@code nodes} in order that is on offer and affordable when its turn comes, one charge each, and
     * passes over the rest; returns how many it bought.
     */
    default int buyEach(List<UpgradeNode> nodes) {
        int bought = 0;
        for (UpgradeNode node : nodes) {
            if (this.buyUpgrade(node)) {
                bought++;
            }
        }
        return bought;
    }

    /**
     * Removes {@code node} and every owned node that depends on it ({@link UpgradeTree#removalFor}), and
     * refunds {@link TowerRefunds#refundFor} them. Returns {@code false} with no effect for a node it doesn't own, and
     * while a wave is out or once the level is over ({@link UpgradeTree#changesAllowed}).
     */
    boolean downgrade(UpgradeNode node);

    /**
     * Makes {@code member} its cluster's or fork's active one in place of the member owned now, for nothing, carries
     * each follow-up of the old member to its counterpart, for nothing, and sells the rest of what came after the old
     * member ({@link UpgradeTree#switchFor}). Returns {@code false} with no effect unless another member is owned, and
     * while a wave is out.
     */
    boolean switchTo(UpgradeNode member);
}
