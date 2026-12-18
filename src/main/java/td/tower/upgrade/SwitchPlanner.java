package td.tower.upgrade;

import td.tower.UpgradeHolder;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Works out one {@link UpgradeSwitch}: replays the owned nodes in the order bought, the new member in the old one's
 * place. An owned node that no longer holds gives its place, for nothing, to the member of its own cluster that holds
 * on top of what is kept, so a chain of follow-ups switches along; one with no such member is sold. Members of one
 * cluster share a price, so nothing carried is charged or refunded.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SwitchPlanner {

    private final UpgradeTree tree;
    private final UpgradeHolder tower;
    private final GameWorld context;

    private SwitchPlanner(UpgradeTree tree, UpgradeHolder tower, GameWorld context) {
        this.tree = tree;
        this.tower = tower;
        this.context = context;
    }

    /** What the tower's owned nodes come to when {@code to} takes {@code from}'s place; empty when {@code to} would not hold there. */
    static Optional<UpgradeSwitch> plan(UpgradeTree tree, UpgradeNode from, UpgradeNode to, UpgradeHolder tower,
                                        GameWorld context) {
        return new SwitchPlanner(tree, tower, context).replay(from, to);
    }

    private Optional<UpgradeSwitch> replay(UpgradeNode from, UpgradeNode to) {
        UpgradeState kept = UpgradeState.none();
        List<UpgradeSwitch.Swap> carried = new ArrayList<>();
        List<UpgradeNode> sold = new ArrayList<>();
        for (UpgradeNode next : this.tower.upgrades().owned()) {
            if (next.equals(from)) {
                if (!this.holds(to, kept)) {
                    return Optional.empty();
                }
                kept = kept.with(to);
            } else if (this.holds(next, kept)) {
                kept = kept.with(next);
            } else {
                Optional<UpgradeNode> counterpart = this.counterpartOf(next, kept);
                counterpart.ifPresentOrElse(member -> carried.add(new UpgradeSwitch.Swap(next, member)),
                        () -> sold.add(next));
                kept = counterpart.map(kept::with).orElse(kept);
            }
        }
        return Optional.of(new UpgradeSwitch(new UpgradeSwitch.Swap(from, to), carried, sold, kept));
    }

    /**
     * The member of {@code node}'s cluster that holds on top of {@code kept}, where {@code node} itself no longer does:
     * the first in the cluster's order. Empty for a node in no cluster.
     */
    private Optional<UpgradeNode> counterpartOf(UpgradeNode node, UpgradeState kept) {
        return this.tree.clusterOf(node).stream().flatMap(cluster -> cluster.memberIds().stream())
                .flatMap(id -> this.tree.node(id).stream())
                .filter(member -> this.holds(member, kept))
                .findFirst();
    }

    private boolean holds(UpgradeNode node, UpgradeState kept) {
        return this.tree.holds(node, this.tower, kept, this.context);
    }
}
