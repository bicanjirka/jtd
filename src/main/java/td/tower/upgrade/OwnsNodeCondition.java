package td.tower.upgrade;

import td.tower.UpgradeHolder;
import td.world.GameWorld;

import java.util.Set;
import java.util.function.Predicate;

record OwnsNodeCondition(String nodeId) implements UpgradeCondition {

    @Override
    public boolean isSatisfied(UpgradeHolder tower, UpgradeState owned, GameWorld context) {
        return owned.owns(this.nodeId);
    }

    @Override
    public Set<String> missingNodes(UpgradeHolder tower, UpgradeState owned, GameWorld context) {
        return owned.owns(this.nodeId) ? Set.of() : Set.of(this.nodeId);
    }

    @Override
    public boolean lockedOut(Predicate<String> nodeLockedOut) {
        return nodeLockedOut.test(this.nodeId);
    }

    @Override
    public Set<String> requiredNodes() {
        return Set.of(this.nodeId);
    }

    @Override
    public Set<String> mentionedNodes() {
        return Set.of(this.nodeId);
    }
}
