package td.ui.upgrade;

import td.tower.Tower;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.control.GameKey;
import td.ui.render.InfoSheet;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.upgrade.UpgradeTreeLayout.Shared;
import td.ui.upgrade.UpgradeTreeLayout.Spot;
import td.world.GameWorld;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** The tooltip each spot of a tower's tree opens now: a node, a tier's numeral strip, its gate, an empty shared slot. */
final class UpgradeSpotSheetText {

    private final Tower tower;
    private final GameWorld world;
    private final Optional<UpgradeTreeLayout> layout;
    private final boolean levelEnded;

    UpgradeSpotSheetText(Tower tower, GameWorld world, Optional<UpgradeTreeLayout> layout, boolean levelEnded) {
        this.tower = tower;
        this.world = world;
        this.layout = layout;
        this.levelEnded = levelEnded;
    }

    /** What {@code node} is and what a click on it does now. */
    SheetTooltip node(UpgradeNode node) {
        return new SheetTooltip(TooltipKey.of("upgrade", node.id()), this.sheetOf(node));
    }

    /** The singles {@code tier}'s numeral strip buys. */
    SheetTooltip strip(int tier) {
        TierFloors floors = new TierFloors(this.tower, this.world, this.layout);
        List<UpgradeNode> offered = floors.offered(tier);
        return new SheetTooltip(TooltipKey.of("upgrade-singles", String.valueOf(tier)),
                UpgradeSheetText.singles(offered, String.valueOf(GameKey.singlesKey(tier)), !floors.anyAffordable(offered)));
    }

    /** A locked tier's gate in numbers, which its line has no room to write. */
    SheetTooltip gate(int tier) {
        return new SheetTooltip(TooltipKey.of("upgrade-gate", String.valueOf(tier)), UpgradeSheetText.gate(tier,
                this.tower.experience().xp(), this.tower.upgradeTree().tiers().get(tier).xp()));
    }

    /** The pick an empty shared slot waits for. */
    SheetTooltip slot(Shared slot) {
        return new SheetTooltip(TooltipKey.of("upgrade-slot", slot.cluster().name() + "@" + slot.spot().x()),
                UpgradeSheetText.pickFirst(this.membersLeftToRight(slot)));
    }

    private InfoSheet sheetOf(UpgradeNode node) {
        UpgradeOffer offer = UpgradeOffer.of(node, this.tower, this.world);
        UpgradeTree tree = this.tower.upgradeTree();
        if (tree.isGranted(node)) {
            return UpgradeSheetText.granted(offer, tree.isHeld(node, this.tower.experience().tierXp(),
                    this.tower.upgrades()));
        }
        if (this.levelEnded) {
            return UpgradeSheetText.hover(offer);
        }
        return UpgradeSheetText.hover(offer, UpgradeHover.of(node, this.tower, this.world), tree);
    }

    private List<String> membersLeftToRight(Shared slot) {
        return slot.bySide().keySet().stream().sorted(Comparator.comparingDouble(member -> this.layout
                .flatMap(laid -> laid.spotOf(member)).map(Spot::x).orElse(0f))).map(UpgradeNode::displayName).toList();
    }
}
