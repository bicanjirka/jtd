package td.tower;

import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.world.GameWorld;

import java.util.List;
import java.util.function.Supplier;

/** Everything written about one tower: its sheet, its live readout, what it applies and what a node says on it. */
final class TowerSheets {

    private final TowerInspector inspector;
    private final AppliedEffects applied;
    private final LiveSheet liveSheet;
    private final NodeWording nodeWords;
    private final TowerStatuses statuses;
    private final ShotArming arming;
    private final int paid;

    TowerSheets(TowerBlueprint<?> blueprint, GameWorld context, TowerKind kind, TowerParts parts, UpgradeHolder holder,
                TowerUpgrades upgrades, TowerExperience experience, TowerAccounting accounting, int paid) {
        TowerBaseStats base = blueprint.base();
        TowerStatPublisher published = parts.published();
        TowerSheetContent content = kind.sheet();
        Supplier<OwnedMechanics<? extends Mechanic>> mechanics = kind::ownedMechanics;
        SheetRows rows = new SheetRows(base, new AttackRows(base, published.authored(), parts.site()::cellPixels), content);
        TowerStatParts statParts = new TowerStatParts(published, upgrades, context.towers());
        this.applied = new AppliedEffects(published, upgrades, content);
        this.inspector = new TowerInspector(blueprint.type(), published, upgrades, content, this.applied, rows, statParts,
                experience, accounting, context.waves());
        this.liveSheet = new LiveSheet(published, upgrades, content, rows, statParts);
        this.nodeWords = new NodeWording(holder, context, published, rows, mechanics);
        this.statuses = parts.statuses();
        this.arming = parts.arming();
        this.paid = paid;
    }

    /** What the info panel shows of the tower, called {@code displayName} now. */
    TowerInspection inspect(String displayName) {
        return this.inspector.inspect(displayName, this.paid);
    }

    /** Game loop only: reads statuses and mechanic state. */
    FightReadout liveReadout() {
        return this.liveSheet.readout(this.statuses.states(), this.arming.procs(), this.arming.shotsBegun());
    }

    /**
     * Every effect the tower puts on enemies or gives towers, first its own, then each owned node's procs and
     * mechanics in purchase order. Game loop only.
     */
    List<AppliedEffect> applies() {
        return this.applied.now();
    }

    /** What {@code node} says on any tower of this kind. */
    NodeWords wordsOf(UpgradeNode node) {
        return this.nodeWords.of(node);
    }
}
