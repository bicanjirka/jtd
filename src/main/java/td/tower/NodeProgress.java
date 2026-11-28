package td.tower;

import td.tower.upgrade.UpgradeState;

import java.util.Optional;

/** How far a counting node is toward its next go: {@code count} of {@code of}. */
public record NodeProgress(String nodeId, int count, int of) {

    /** The counting node {@code nodeId} at {@code count} of {@code of}, when {@code upgrades} owns it. */
    public static Optional<NodeProgress> ifOwned(UpgradeState upgrades, String nodeId, int count, int of) {
        return upgrades.owned().stream().anyMatch(node -> node.id().equals(nodeId))
                ? Optional.of(new NodeProgress(nodeId, count, of))
                : Optional.empty();
    }
}
