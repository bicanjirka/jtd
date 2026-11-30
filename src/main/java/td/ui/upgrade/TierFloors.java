package td.ui.upgrade;

import td.tower.Tower;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/** What each tier's numeral strip offers a tower now: the singles a click on it buys, and the floor it shows. */
final class TierFloors {

    private final Tower tower;
    private final GameWorld world;
    private final Optional<UpgradeTreeLayout> layout;

    TierFloors(Tower tower, GameWorld world, Optional<UpgradeTreeLayout> layout) {
        this.tower = tower;
        this.world = world;
        this.layout = layout;
    }

    /** {@code tier}'s singles on offer now, money aside, left to right. */
    List<UpgradeNode> offered(int tier) {
        UpgradeTree tree = this.tower.upgradeTree();
        List<UpgradeNode> offered = tree.singlesIn(tier).stream()
                .filter(node -> tree.offers(node, this.tower, this.world)).toList();
        return this.layout.map(laid -> laid.leftToRight(offered)).orElse(offered);
    }

    /** Whether the strip would buy anything now: the credits cover at least one of what it offers. */
    boolean anyAffordable(List<UpgradeNode> offered) {
        return offered.stream().anyMatch(node -> this.world.economy().canPay(node.price()));
    }

    /** Each tier's floor: its gate while locked, else its singles' button, hovered on {@code hoveredTier}. */
    List<TierFloor> all(Map<UpgradeNode, UpgradeNodeState> states, OptionalInt hoveredTier) {
        UpgradeTree tree = this.tower.upgradeTree();
        int xp = this.tower.experience().xp();
        List<TierFloor> floors = new ArrayList<>();
        for (int tier = 0; tier < tree.tiers().size(); tier++) {
            if (!tree.isOpen(tier, this.tower, this.world)) {
                floors.add(new TierFloor.Gate(xp, tree.tiers().get(tier).xp()));
                continue;
            }
            List<UpgradeNode> offered = this.offered(tier);
            if (!offered.isEmpty()) {
                floors.add(new TierFloor.Singles(!this.anyAffordable(offered), hoveredTier.equals(OptionalInt.of(tier))));
            } else if (allOwned(tree.singlesIn(tier), states)) {
                floors.add(new TierFloor.Bought());
            } else {
                floors.add(new TierFloor.Empty());
            }
        }
        return floors;
    }

    private static boolean allOwned(List<UpgradeNode> singles, Map<UpgradeNode, UpgradeNodeState> states) {
        return !singles.isEmpty()
                && singles.stream().allMatch(node -> states.get(node).look() == UpgradeNodeState.Look.OWNED);
    }
}
