package td.tower;

import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeTree;

import java.util.List;

/** What a tower owns and what that makes of it, as its sheet reads them from any thread. */
interface InspectedUpgrades {

    /** The nodes it owns. */
    UpgradeState upgrades();

    UpgradeTree upgradeTree();

    /** Every node whose effects it holds: its earned tiers' own nodes, then what it owns, in purchase order. */
    List<UpgradeNode> heldNodes();

    /** The mechanics its earned tiers and owned nodes brought. */
    OwnedMechanics<? extends Mechanic> mechanics();

    /** What {@code node} says to the player. */
    NodeWords wordsOf(UpgradeNode node);
}
