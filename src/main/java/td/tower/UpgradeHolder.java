package td.tower;

import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeTree;

/** What an upgrade tree asks of the tower it is asked about: its tree, the nodes it owns and the XP it has earned. */
public interface UpgradeHolder {
    /** {@link UpgradeTree#none()} for a tower without upgrades. */
    UpgradeTree upgradeTree();

    /** Owned upgrade nodes, as one snapshot. */
    UpgradeState upgrades();

    TowerExperience experience();
}
