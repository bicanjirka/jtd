package td.tower.upgrade;

import td.tower.UpgradeHolder;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Works out one {@link UpgradePath}: gathers what the target lacks, prerequisites first, on a state that assumes each
 * gathered step bought, then judges the steps in order the way a purchase would.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class PathPlanner {

    private final UpgradeTree tree;
    private final UpgradeHolder tower;
    private final GameWorld context;
    private final UpgradeNode target;
    private final List<UpgradeNode> steps = new ArrayList<>();
    private UpgradeState assumed;
    private Optional<UpgradePath.Block> block = Optional.empty();

    private PathPlanner(UpgradeTree tree, UpgradeHolder tower, GameWorld context, UpgradeNode target) {
        this.tree = tree;
        this.tower = tower;
        this.context = context;
        this.target = target;
        this.assumed = tower.upgrades();
    }

    static UpgradePath plan(UpgradeTree tree, UpgradeNode target, UpgradeHolder tower, GameWorld context) {
        return new PathPlanner(tree, tower, context, target).plan();
    }

    private UpgradePath plan() {
        UpgradeState owned = this.tower.upgrades();
        if (owned.owns(this.target.id())) {
            return this.blocked(UpgradePath.Reason.OWNED);
        }
        if (this.tree.node(this.target.id()).filter(this.target::equals).isEmpty()) {
            return this.blocked(UpgradePath.Reason.UNREACHABLE);
        }
        if (this.tree.isLockedOut(this.target, owned)) {
            return this.blocked(UpgradePath.Reason.LOCKED_OUT);
        }
        this.gather(this.target);
        UpgradeState state = owned;
        for (UpgradeNode step : this.steps) {
            UpgradeState before = state;
            this.judge(step, before).ifPresent(reason -> this.blockAt(step, reason));
            state = state.with(step);
        }
        return new UpgradePath(this.target, this.steps, this.block,
                this.tree.newlyLockedOut(owned, state));
    }

    private UpgradePath blocked(UpgradePath.Reason reason) {
        return new UpgradePath(this.target, List.of(), Optional.of(new UpgradePath.Block(this.target, reason)), List.of());
    }

    private void gather(UpgradeNode node) {
        List<String> missing = node.requires().missingNodes(this.tower, this.assumed, this.context).stream().sorted().toList();
        for (String id : missing) {
            this.tree.node(id).ifPresentOrElse(needed -> this.gatherNeeded(needed, node.requires()),
                    () -> this.blockAt(node, UpgradePath.Reason.UNREACHABLE));
        }
        if (!this.assumed.owns(node.id())) {
            this.steps.add(node);
            this.assumed = this.assumed.with(node);
        }
    }

    /** Gathers {@code needed}, which {@code requires} misses, unless it is locked out or a pick to leave to the player. */
    private void gatherNeeded(UpgradeNode needed, UpgradeCondition requires) {
        if (this.tree.isLockedOut(needed, this.assumed)) {
            this.blockAt(needed, UpgradePath.Reason.LOCKED_OUT);
        } else if (this.offTheTargetsLine(needed)) {
            this.blockAt(new UpgradePath.Block(needed, UpgradePath.Reason.CHOOSE_FIRST,
                    this.alternativesTo(needed.id(), requires)));
        } else if (!this.assumed.owns(needed.id())) {
            this.gather(needed);
        }
    }

    /**
     * A cluster's pick the player didn't click, off the target's line: the path must not make it for them. A pick the
     * target's line starts from, or whose branch the target belongs to, is the player's by clicking the target.
     */
    private boolean offTheTargetsLine(UpgradeNode node) {
        if (this.tree.clusterOf(node).isEmpty() || this.tree.firstOf(this.target).equals(node)) {
            return false;
        }
        return this.tree.branchOf(this.target).filter(member -> this.isOnBranch(member, node)).isEmpty();
    }

    /** Whether {@code node} is {@code member} or a member that one's branch hides behind, back to the first. */
    private boolean isOnBranch(UpgradeNode member, UpgradeNode node) {
        return member.equals(node) || this.tree.branchOf(member).filter(before -> this.isOnBranch(before, node)).isPresent();
    }

    /** The other nodes that, owned instead of {@code id}, would leave {@code requires} no longer missing it. */
    private List<UpgradeNode> alternativesTo(String id, UpgradeCondition requires) {
        return requires.mentionedNodes().stream().sorted()
                .filter(other -> !other.equals(id) && !this.assumed.owns(other))
                .flatMap(other -> this.tree.node(other).stream())
                .filter(other -> !requires.missingNodes(this.tower, this.assumed.with(other), this.context).contains(id))
                .toList();
    }

    private Optional<UpgradePath.Reason> judge(UpgradeNode step, UpgradeState state) {
        if (this.tree.isLockedOut(step, state)) {
            return Optional.of(UpgradePath.Reason.LOCKED_OUT);
        }
        if (!this.tree.xpMet(step.tier(), this.tower, this.context)) {
            return Optional.of(UpgradePath.Reason.XP);
        }
        if (!step.requires().isSatisfied(this.tower, state, this.context)) {
            return Optional.of(UpgradePath.Reason.UNREACHABLE);
        }
        return Optional.empty();
    }

    private void blockAt(UpgradeNode node, UpgradePath.Reason reason) {
        this.blockAt(new UpgradePath.Block(node, reason));
    }

    private void blockAt(UpgradePath.Block first) {
        this.block = this.block.or(() -> Optional.of(first));
    }
}
