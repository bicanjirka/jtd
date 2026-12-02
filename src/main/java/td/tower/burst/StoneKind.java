package td.tower.burst;

import td.tower.upgrade.UpgradeNode;

import java.util.List;
import java.util.Map;

/** The stone a Burst throws, as the stone nodes it owns make it: what its cup and its stones in flight show. */
public enum StoneKind {
    PLAIN,
    FLINT,
    SHARP,
    HARD;

    /**
     * The kind the last node of {@code owned} (in purchase order) that {@code stones} names makes; plain when it owns
     * none of them.
     */
    static StoneKind lastBought(List<UpgradeNode> owned, Map<String, StoneKind> stones) {
        // Asked for every Burst in every frame, so a plain loop from the newest node back.
        for (int i = owned.size() - 1; i >= 0; i--) {
            String id = owned.get(i).id();
            if (stones.containsKey(id)) {
                return stones.get(id);
            }
        }
        return PLAIN;
    }
}
