package td.tower;

import td.enemy.EnemyWalk;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;
import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeTree;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * How a tower grows: the XP it earns, with the fraction XP cannot hold carried to the next earning, the mechanics
 * its earned tiers bring, and the tick its highest open tier last rose. XP opens a tier on the game loop and a paid
 * unlock on the EDT, so both the count of earned tiers and the highest open one are watched each turn, which catches
 * either.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class TowerGrowth {

    private final UpgradeHolder owner;
    private final GameWorld world;
    private final TowerExperience experience;
    private final TowerStatPublisher published;
    private final Supplier<OwnedMechanics<? extends Mechanic>> mechanics;
    /** How many mobs had gone live when the tower was built; only later ones count for its XP. */
    private final long entriesBeforeBuilt;
    private volatile TierRise tierRise = TierRise.none();
    // The tick of the tower's first turn when it was placed in play; empty for one a save brought back.
    private volatile OptionalInt placedAtTick = OptionalInt.empty();
    private volatile boolean restored;
    // The highest open tier at the tower's last turn; -1 before its first, so a tower built or loaded high has not risen.
    private int seenTier = -1;
    // The tiers earned when their own nodes' mechanics were last granted.
    private int grantedTiers;
    private float xpRemainder;

    TowerGrowth(UpgradeHolder owner, GameWorld world, TowerExperience experience, TowerStatPublisher published,
                Supplier<OwnedMechanics<? extends Mechanic>> mechanics, long entriesBeforeBuilt) {
        this.entriesBeforeBuilt = entriesBeforeBuilt;
        this.owner = owner;
        this.world = world;
        this.experience = experience;
        this.published = published;
        this.mechanics = mechanics;
    }

    /** Whether the mob of {@code walk} went live after the tower was built, so the tower may earn from it. */
    boolean sawEnter(EnemyWalk walk) {
        return walk.entryOrdinal() > this.entriesBeforeBuilt;
    }

    /** The start of the tower's turn at {@code gameTime}: notes a risen tier, and holds what its earned tiers bring. */
    void beginTurn(int gameTime) {
        int open = this.owner.upgradeTree().highestOpenTier(this.owner, this.world);
        if (this.seenTier >= 0 && open > this.seenTier) {
            this.tierRise = new TierRise(this.seenTier, open, gameTime);
        }
        if (this.seenTier < 0 && !this.restored) {
            this.placedAtTick = OptionalInt.of(gameTime);
        }
        this.seenTier = open;
        this.grantEarnedTiers();
    }

    /**
     * Adds {@code bounty} plus {@code bonus} of it to its XP; a tier that opens brings its mechanics at once and lets
     * every tower recompute.
     */
    void earn(int bounty, float bonus) {
        float exact = bounty * (1f + bonus) + this.xpRemainder;
        int whole = (int) Math.floor(exact + 1e-4f);
        this.xpRemainder = Math.max(0f, exact - whole);
        int earnedBefore = this.tiersEarned();
        this.experience.earn(whole);
        if (this.tiersEarned() != earnedBefore) {
            this.grantEarnedTiers();
            this.world.towers().recalculateAllStats();
        }
    }

    /** Takes up a saved game's {@code xp} and the fraction it {@code carried}: a tower brought back was not placed now. */
    void restore(int xp, float carried) {
        this.experience.restore(xp);
        this.xpRemainder = carried;
        this.restored = true;
        this.grantEarnedTiers();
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

    /** Ticks since its first turn after it was placed, within {@code window}; empty for one a save brought back. */
    OptionalInt ticksSincePlaced(int gameTime, int window) {
        return MomentMemory.ticksSince(this.placedAtTick, gameTime, window);
    }

    private int tiersEarned() {
        return this.owner.upgradeTree().tiersEarned(this.experience.xp(), this.published.upgrades());
    }

    /** Holds what the own nodes of the tiers it has earned bring, whenever their count moved. */
    private void grantEarnedTiers() {
        UpgradeTree tree = this.owner.upgradeTree();
        UpgradeState owned = this.published.upgrades();
        int xp = this.experience.xp();
        int earned = tree.tiersEarned(xp, owned);
        if (earned != this.grantedTiers) {
            this.grantedTiers = earned;
            this.mechanics.get().grant(tree.earnedTierNodes(xp, owned));
        }
    }
}
