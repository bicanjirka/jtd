package td.ui.upgrade;

import td.tower.NodeWords;
import td.tower.Tower;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.ui.render.IconFace;
import td.ui.sheet.TermLooks;
import td.world.GameWorld;

import java.util.List;
import java.util.Optional;

/**
 * One node of the tree as its hover describes it, read once per refresh.
 *
 * @param tierOpen whether the node's tier is open
 * @param tierNeed what opens the tier while it isn't, e.g. {@code "Tier I · XP 40 / 60"}; empty once it is
 * @param cluster  the name of the cluster or fork it is a member of, empty outside one
 * @param rivals   the other members of its cluster, empty outside one
 * @param words    what it adds to the tower: its stat rows, then its sentences
 * @param face     the icon of the line it belongs to, at the level it brings the line to
 * @param addsTo   the name of the line's first node when this deepens a line, else empty
 */
record UpgradeOffer(UpgradeNode node, boolean tierOpen, String tierNeed, Optional<String> cluster,
                    List<UpgradeNode> rivals, NodeWords words, IconFace face, Optional<String> addsTo) {

    UpgradeOffer {
        rivals = List.copyOf(rivals);
    }

    /** {@code node} of {@code tower}'s tree, as it stands for the tower now. */
    static UpgradeOffer of(UpgradeNode node, Tower tower, GameWorld world) {
        UpgradeTree tree = tower.upgradeTree();
        int tier = node.tier();
        boolean open = tree.isOpen(tier, tower, world);
        Optional<UpgradeCluster> cluster = tree.clusterOf(node);
        List<UpgradeNode> rivals = cluster.map(c -> c.memberIds().stream().filter(id -> !id.equals(node.id()))
                .map(id -> tree.node(id).orElseThrow()).toList()).orElse(List.of());
        int level = tree.levelOf(node);
        return new UpgradeOffer(node, open, open ? "" : tierNeed(tree, tier, tower, world),
                cluster.map(UpgradeCluster::name), rivals, tower.wordsOf(node),
                TermLooks.faceOfLine(tower.getType(), tree.artNodeOf(node), level),
                level > 1 ? Optional.of(tree.firstOf(node).displayName()) : Optional.empty());
    }

    /** The lowest tier up to {@code tier} that stays closed, and the XP it lacks. */
    private static String tierNeed(UpgradeTree tree, int tier, Tower tower, GameWorld world) {
        for (int t = 1; t <= tier; t++) {
            if (!tree.xpMet(t, tower, world)) {
                return UpgradeTier.nameOf(t) + " · XP " + tower.experience().xp() + " / " + tree.tiers().get(t).xp();
            }
        }
        return "";
    }

    /** Whether it is one of a cluster's members. */
    boolean inCluster() {
        return !this.rivals.isEmpty();
    }
}
