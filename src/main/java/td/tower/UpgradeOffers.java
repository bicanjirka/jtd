package td.tower;

import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.List;

/** What a tower puts on offer and how it words it. */
public interface UpgradeOffers {
    /** What it may buy now, money aside ({@link UpgradeTree#offered}). */
    List<UpgradeNode> offeredUpgrades(GameWorld context);

    /** What {@code node} says to the player: its value rows and its sentences. */
    NodeWords wordsOf(UpgradeNode node);
}
