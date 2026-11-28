package td.tower.upgrade;

import td.tower.UpgradeHolder;
import td.world.GameWorld;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

record AndCondition(UpgradeCondition left, UpgradeCondition right) implements UpgradeCondition {

    @Override
    public boolean isSatisfied(UpgradeHolder tower, UpgradeState owned, GameWorld context) {
        return this.left.isSatisfied(tower, owned, context) && this.right.isSatisfied(tower, owned, context);
    }

    @Override
    public Set<String> requiredNodes() {
        Set<String> both = new HashSet<>(this.left.requiredNodes());
        both.addAll(this.right.requiredNodes());
        return both;
    }

    @Override
    public Set<String> mentionedNodes() {
        Set<String> both = new HashSet<>(this.left.mentionedNodes());
        both.addAll(this.right.mentionedNodes());
        return both;
    }

    @Override
    public Set<String> missingNodes(UpgradeHolder tower, UpgradeState owned, GameWorld context) {
        Set<String> both = new HashSet<>(this.left.missingNodes(tower, owned, context));
        both.addAll(this.right.missingNodes(tower, owned, context));
        return both;
    }

    @Override
    public boolean lockedOut(Predicate<String> nodeLockedOut) {
        return this.left.lockedOut(nodeLockedOut) || this.right.lockedOut(nodeLockedOut);
    }
}
