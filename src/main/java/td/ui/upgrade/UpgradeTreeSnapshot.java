package td.ui.upgrade;

import td.tower.Tower;
import td.tower.upgrade.UpgradeNode;
import td.ui.tower.TowerBodyLooks;
import td.ui.upgrade.UpgradeTreeLayout.Showing;
import td.world.GameWorld;

import java.awt.Graphics2D;
import java.util.List;
import java.util.Map;

/** All that is painted of a tower's tree: while two of them are equal, the tree looks the same. */
record UpgradeTreeSnapshot(Tower tower, Map<UpgradeNode, UpgradeNodeState> states, Pointed pointed, Tiers tiers) {

    /** What the pointer marks, and the side it has the shared slots show. */
    record Pointed(UpgradeHighlight highlight, Showing showing) {
    }

    /** The tower's XP, the highest tier it opens and what each tier's floor shows. */
    record Tiers(int xp, int open, List<TierFloor> floors) {

        /** {@code tower}'s as they stand now, over {@code floors}. */
        static Tiers of(Tower tower, GameWorld world, List<TierFloor> floors) {
            return new Tiers(tower.experience().xp(), tower.upgradeTree().highestOpenTier(tower, world), floors);
        }
    }

    void paint(Graphics2D g, UpgradeTreeLayout layout) {
        new UpgradeTreePainter(layout, this.tower.upgradeTree(), TowerBodyLooks.bodyLookOf(this.tower),
                this.tower.getType(), this.tower).paint(g, this.states, this.pointed.highlight(), this.pointed.showing(),
                this.tiers.open(), this.tiers.floors());
    }
}
