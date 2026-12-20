package td.tower.sniper;

import td.tower.upgrade.UpgradeNode;

import java.util.List;
import java.util.Map;

/** The barrel of a Sniper's rifle, as the rounds it picked make it: what the rifle shows of that pick. */
public enum BarrelKind {
    PLAIN,
    /** Thick, for heavier rounds. */
    HEAVY,
    /** A ribbon tied round it, for killing sprees. */
    RIBBONED;

    /** The kind the first node of {@code owned} that {@code barrels} names makes; plain when it owns none of them. */
    static BarrelKind of(List<UpgradeNode> owned, Map<String, BarrelKind> barrels) {
        // Asked for every Sniper in every frame, so a plain loop.
        for (int i = 0; i < owned.size(); i++) {
            String id = owned.get(i).id();
            if (barrels.containsKey(id)) {
                return barrels.get(id);
            }
        }
        return PLAIN;
    }
}
