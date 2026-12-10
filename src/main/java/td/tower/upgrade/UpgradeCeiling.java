package td.tower.upgrade;

import td.tower.TowerStat;

import java.util.LinkedHashMap;
import java.util.Map;

/** The most a tower's tree can give it. */
public final class UpgradeCeiling {

    private UpgradeCeiling() {
    }

    /** The most flat {@code stat} a tower can hold of {@code tree} at once: every tier's and node's, one of each cluster. */
    public static float flat(UpgradeTree tree, TowerStat stat) {
        float most = 0f;
        for (UpgradeTier tier : tree.tiers()) {
            most += tier.bonus().flat(stat);
        }
        Map<String, Float> bestOfEach = new LinkedHashMap<>();
        for (UpgradeNode node : tree.nodes()) {
            String pick = tree.clusterOf(node).map(cluster -> cluster.memberIds().getFirst()).orElse(node.id());
            bestOfEach.merge(pick, Math.max(0f, node.effects().modifiers().flat(stat)), Math::max);
        }
        for (float best : bestOfEach.values()) {
            most += best;
        }
        return most;
    }
}
