package td.tower;

import td.economy.EconomyDelta;
import td.economy.Refund;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradePath;
import td.tower.upgrade.UpgradeRemoval;
import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeSwitch;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A tower's nodes changing hands. Buying, downgrading and switching are each a check-and-act: the tree says what the
 * change is, this applies it whole, and the result is the only way to see what happened. A change publishes the
 * nodes with their stats as one value, then lets every tower recompute, since what this one gives may have moved.
 */
final class TowerUpgrades implements InspectedUpgrades {

    private final Tower owner;
    private final GameWorld world;
    private final TowerStatPublisher published;
    private final TowerPurchases purchases;
    private final TowerExperience experience;
    private final Supplier<OwnedMechanics<? extends Mechanic>> mechanics;
    // Downgraded on the EDT, forgotten by the tick thread at the start of the tower's next turn.
    private final AtomicReference<List<UpgradeNode>> removedSinceTick = new AtomicReference<>(List.of());
    // Asked for every tower on every frame build, so rebuilt only when the owned nodes change.
    private final KeptAnswer<UpgradeState, List<UpgradeNode>> offered = KeptAnswer.byIdentity();
    private final Function<UpgradeState, List<UpgradeNode>> offering;

    TowerUpgrades(Tower owner, GameWorld world, TowerStatPublisher published, TowerPurchases purchases,
                  TowerExperience experience, Supplier<OwnedMechanics<? extends Mechanic>> mechanics) {
        this.owner = owner;
        this.world = world;
        this.published = published;
        this.purchases = purchases;
        this.experience = experience;
        this.mechanics = mechanics;
        this.offering = _ -> List.copyOf(owner.upgradeTree().offered(owner, world));
    }

    /** Asked of the tower, the one every other reader of its nodes asks. */
    @Override
    public UpgradeState upgrades() {
        return this.owner.upgrades();
    }

    @Override
    public UpgradeTree upgradeTree() {
        return this.owner.upgradeTree();
    }

    @Override
    public List<UpgradeNode> heldNodes() {
        return this.upgradeTree().heldNodes(this.experience.xp(), this.upgrades());
    }

    @Override
    public OwnedMechanics<? extends Mechanic> mechanics() {
        return this.mechanics.get();
    }

    @Override
    public NodeWords wordsOf(UpgradeNode node) {
        return this.owner.wordsOf(node);
    }

    /** The tiers its XP has opened now, whose bonuses it holds. */
    int tiersEarned() {
        return this.tiersEarnedWith(this.published.upgrades());
    }

    /** The tiers its XP opens for a tower owning {@code owned}. */
    int tiersEarnedWith(UpgradeState owned) {
        return this.upgradeTree().tiersEarned(this.experience.xp(), owned);
    }

    /** What is offered reads only the owned nodes (a gate is what reads the board), so it is kept until they change. */
    List<UpgradeNode> offered() {
        return this.offered.get(this.upgrades(), this.offering);
    }

    /** Pays for {@code node} and owns it; {@code false} with no effect if the tree does not offer it or it is unaffordable. */
    boolean buy(UpgradeNode node) {
        if (!this.upgradeTree().offers(node, this.owner, this.world)) {
            return false;
        }
        if (!this.world.economy().doPay(node.price())) {
            return false;
        }
        this.own(List.of(node));
        return true;
    }

    /** Buys {@code target} with every node it needs first, in one charge; {@code false} with no effect otherwise. */
    boolean buyPath(UpgradeNode target) {
        UpgradePath path = this.upgradeTree().planPath(target, this.owner, this.world);
        if (!path.isOpen() || !this.world.economy().doPay(path.total())) {
            return false;
        }
        this.own(path.steps());
        return true;
    }

    /** Adds {@code bought}, paid for, in order. */
    private void own(List<UpgradeNode> bought) {
        UpgradeState next = this.published.upgrades();
        for (UpgradeNode node : bought) {
            // A tier's unlock brings its mechanics once the tier is earned, with the free tiers' own.
            if (!this.upgradeTree().isUnlock(node)) {
                this.mechanics.get().add(node);
            }
            next = next.with(node);
            this.purchases.bought(node);
        }
        this.published.adopt(next);
        // This tower's contribution to its neighbours may have changed, so every tower recomputes.
        this.world.towers().recalculateAllStats();
    }

    /** What selling it pays back of everything paid: the tower at the price it was bought for, and every node it owns. */
    Refund sellRefund() {
        return this.purchases.sellRefund(this.upgrades().owned());
    }

    /** What a downgrade that takes {@code removal} away gives back. */
    Refund refundFor(UpgradeRemoval removal) {
        return this.purchases.refundFor(this.upgrades().owned(), removal.kept().owned());
    }

    /** What switching by {@code change} gives back: what selling the upgrades it sells would pay. */
    Refund refundFor(UpgradeSwitch change) {
        List<UpgradeNode> owned = this.upgrades().owned();
        return this.purchases.refundFor(owned, owned.stream().filter(node -> !change.sold().contains(node)).toList());
    }

    /** Removes {@code node} and what depends on it, and refunds them; {@code false} with no effect otherwise. */
    boolean downgrade(UpgradeNode node) {
        UpgradeRemoval removal = this.upgradeTree().removalFor(node, this.owner, this.world);
        if (removal.isEmpty() || !UpgradeTree.changesAllowed(this.world)) {
            return false;
        }
        int refund = this.refundFor(removal).total();
        this.mechanics.get().remove(removal.removed());
        this.published.adopt(removal.kept());
        this.removedSinceTick.accumulateAndGet(removal.removed(), TowerUpgrades::concatenated);
        removal.removed().forEach(this.purchases::removed);
        this.world.towers().recalculateAllStats();
        this.world.economy().apply(EconomyDelta.credits(refund));
        return true;
    }

    /** Makes {@code member} its cluster's active one and sells what followed the old one; {@code false} with no effect otherwise. */
    boolean switchTo(UpgradeNode member) {
        Optional<UpgradeSwitch> change = this.upgradeTree().switchFor(member, this.owner, this.world)
                .filter(_ -> UpgradeTree.changesAllowed(this.world));
        change.ifPresent(this::apply);
        return change.isPresent();
    }

    private void apply(UpgradeSwitch switched) {
        int refund = this.refundFor(switched).total();
        List<UpgradeNode> gone = concatenated(List.of(switched.from()), switched.sold());
        this.mechanics.get().remove(gone);
        this.mechanics.get().add(switched.to());
        this.published.adopt(switched.kept());
        this.removedSinceTick.accumulateAndGet(gone, TowerUpgrades::concatenated);
        switched.sold().forEach(this.purchases::removed);
        this.purchases.switched(switched.from(), switched.to());
        this.world.towers().recalculateAllStats();
        this.world.economy().apply(EconomyDelta.credits(refund));
    }

    /** The nodes given up since this was last asked, oldest first: for the game loop to forget what it held for them. */
    List<UpgradeNode> takeRemoved() {
        return this.removedSinceTick.getAndSet(List.of());
    }

    private static List<UpgradeNode> concatenated(List<UpgradeNode> first, List<UpgradeNode> second) {
        List<UpgradeNode> all = new ArrayList<>(first);
        all.addAll(second);
        return List.copyOf(all);
    }
}
