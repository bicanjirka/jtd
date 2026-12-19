package td.tower;

import td.enemy.WalkReach;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeTree;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * How a tower grows: the XP it earns, with the fraction XP cannot hold carried to the next earning, the mechanics
 * its earned tiers bring, the tick its highest open tier last rose and the last node it bought. The highest open tier
 * and the owned nodes are watched each turn, since playtesting's waiver opens tiers and purchases come from the EDT;
 * the tiers held move only with XP and with playtesting's grant of them all.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class TowerGrowth {

    private final Tower owner;
    private final GameWorld world;
    private final TowerExperience experience;
    private final Supplier<OwnedMechanics<? extends Mechanic>> mechanics;
    /** How many mobs had gone live when the tower was built; only later ones count for its XP. */
    private final long entriesBeforeBuilt;
    private volatile TierRise tierRise = TierRise.none();
    // The tick of the tower's first turn when it was placed in play; empty for one a save brought back.
    private volatile OptionalInt placedAtTick = OptionalInt.empty();
    private volatile boolean restored;
    private volatile Optional<NodeBought> nodeBought = Optional.empty();
    // The owned nodes at the tower's last turn.
    private UpgradeState seenOwned = UpgradeState.none();
    // The highest open tier at the tower's last turn; -1 before its first, so a tower built or loaded high has not risen.
    private int seenTier = -1;
    // The tiers held when their own nodes' mechanics were last granted.
    private int grantedTiers;
    private float xpRemainder;

    TowerGrowth(Tower owner, GameWorld world, TowerExperience experience,
                Supplier<OwnedMechanics<? extends Mechanic>> mechanics, long entriesBeforeBuilt) {
        this.entriesBeforeBuilt = entriesBeforeBuilt;
        this.owner = owner;
        this.world = world;
        this.experience = experience;
        this.mechanics = mechanics;
    }

    /** Whether the mob of {@code walk} went live after the tower was built, so the tower may earn from it. */
    boolean sawEnter(WalkReach walk) {
        return walk.entryOrdinal() > this.entriesBeforeBuilt;
    }

    /** The start of the tower's turn at {@code gameTime}: notes a risen tier, and holds what its tiers bring. */
    void beginTurn(int gameTime) {
        int open = this.owner.upgradeTree().highestOpenTier(this.owner, this.world);
        if (this.seenTier >= 0 && open > this.seenTier) {
            this.tierRise = new TierRise(this.seenTier, open, gameTime);
        }
        boolean firstTurn = this.seenTier < 0;
        if (firstTurn && !this.restored) {
            this.placedAtTick = OptionalInt.of(gameTime);
        }
        this.seenTier = open;
        this.noteBought(gameTime, firstTurn && this.restored);
        this.syncHeldTiers();
    }

    /**
     * Stamps the newest owned node if the last turn did not own it. What a save brought back was bought before, so the
     * first turn of a restored tower only takes note of it.
     */
    private void noteBought(int gameTime, boolean restoredNow) {
        UpgradeState owned = this.owner.upgrades();
        UpgradeState seen = this.seenOwned;
        this.seenOwned = owned;
        if (owned == seen || owned.owned().isEmpty() || restoredNow) {
            return;
        }
        UpgradeNode newest = owned.owned().getLast();
        if (!seen.owns(newest.id())) {
            this.nodeBought = Optional.of(new NodeBought(newest, this.kindOf(newest, owned), gameTime));
        }
    }

    private NodeBought.Kind kindOf(UpgradeNode node, UpgradeState owned) {
        UpgradeTree tree = this.owner.upgradeTree();
        if (tree.clusterOf(node).isPresent()) {
            return NodeBought.Kind.PICK;
        }
        if (node.tier() > 0 && owned.owned().stream().noneMatch(other -> other != node && other.tier() == node.tier())) {
            return NodeBought.Kind.TIER;
        }
        return this.mechanics.get().catalogue().mechanicsOf(node).isEmpty() ? NodeBought.Kind.NODE
                : NodeBought.Kind.MECHANIC;
    }

    /**
     * Adds {@code bounty} plus {@code bonus} of it to its XP; a tier that opens and gives brings its mechanics at once
     * and lets every tower it reaches recompute. Earning nothing takes up the tiers playtesting just granted or took back.
     * Once the level is over it earns nothing.
     */
    void earn(int bounty, float bonus) {
        if (this.world.economy().isClosed()) {
            return;
        }
        float exact = bounty * (1f + bonus) + this.xpRemainder;
        int whole = (int) Math.floor(exact + 1e-4f);
        this.xpRemainder = Math.max(0f, exact - whole);
        this.experience.earn(whole);
        this.syncHeldTiers();
    }

    /** Takes up a saved game's {@code xp} and the fraction it {@code carried}: a tower brought back was not placed now. */
    void restore(int xp, float carried) {
        this.experience.restore(xp);
        this.xpRemainder = carried;
        this.restored = true;
        this.grantHeldTiers();
        this.world.towers().recalculateAllStats();
    }

    /** The fraction of a point of XP the last earning left over. */
    float xpCarried() {
        return this.xpRemainder;
    }

    /** The last rise of its highest open tier. */
    TierRise tierRise() {
        return this.tierRise;
    }

    /** The last node it bought, stamped on its first turn after the purchase; empty before one, and for a save's. */
    Optional<NodeBought> nodeBought() {
        return this.nodeBought;
    }

    /** Ticks since its first turn after it was placed, within {@code window}; empty for one a save brought back. */
    OptionalInt ticksSincePlaced(int gameTime, int window) {
        return MomentMemory.ticksSince(this.placedAtTick, gameTime, window);
    }

    /** {@link #grantHeldTiers}, and lets every tower it reaches recompute when the tiers it holds moved. */
    private void syncHeldTiers() {
        int before = this.grantedTiers;
        if (!this.grantHeldTiers()) {
            return;
        }
        if (this.grantedTiers < before) {
            // What a tier taken back gave to others shows only on them.
            this.world.towers().recalculateAllStats();
        } else {
            this.world.towers().recalculateAfterTierOf(this.owner);
        }
    }

    /**
     * Holds what the own nodes of the tiers it holds from the start bring: tier 0's gives from the moment it is built,
     * before its first turn. Call it once, when its kind's mechanics exist.
     */
    void holdStartingTiers() {
        this.grant();
    }

    /** Holds what the own nodes of the tiers it holds bring; whether the count of those tiers moved. */
    private boolean grantHeldTiers() {
        if (this.owner.upgradeTree().tiersHeld(this.experience.tierXp()) == this.grantedTiers) {
            return false;
        }
        this.grant();
        return true;
    }

    private void grant() {
        UpgradeTree tree = this.owner.upgradeTree();
        int xp = this.experience.tierXp();
        this.grantedTiers = tree.tiersHeld(xp);
        this.mechanics.get().grant(tree.earnedTierNodes(xp));
    }
}
