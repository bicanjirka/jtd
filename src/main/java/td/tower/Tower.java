package td.tower;

import td.economy.Refund;
import td.enemy.WalkReach;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeRemoval;
import td.tower.upgrade.UpgradeSwitch;
import td.tower.upgrade.UpgradeTree;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * One tower on the board: everything a tower answers, for what holds whole towers. What uses one part of it takes
 * that part's interface; what nothing takes alone is asked of the whole, here, under the job it belongs to. What one
 * kind of tower holds is reached only through {@link TowerVisitor}.
 */
public interface Tower extends TowerPosition, TowerIdentity, UpgradeHolder, UpgradeOffers, BuffEmitter, SheetSource,
        SpellHolder {

    <R> R accept(TowerVisitor<R> visitor);

    // How far it reaches.

    /** Range in cells, before upgrades and buffs. */
    float baseRange();

    /** Range in pixels, with buffs. */
    float getRangeReal();

    /** How close a target may stand, in pixels, for a tower with a dead zone; 0 for one with none. */
    float getMinimumRangeReal();

    // How its nodes are bought, sold back and switched: each a check-and-act whose result is all there is to see.

    /**
     * Pays for {@code node} and adds it to the owned nodes. Returns {@code false} with no
     * effect if the tree does not offer it or it is unaffordable. It checks and charges in one call, so don't check
     * affordability first.
     */
    boolean buyUpgrade(UpgradeNode node);

    /**
     * Buys {@code target} with every node it needs first ({@link UpgradeTree#planPath}), paying the total
     * in one charge. Returns {@code false} with no effect if any step is blocked or the total is
     * unaffordable.
     */
    boolean buyPath(UpgradeNode target);

    /**
     * Buys each of {@code nodes} in order that is on offer and affordable when its turn comes, one charge each, and
     * passes over the rest; returns how many it bought.
     */
    default int buyEach(List<UpgradeNode> nodes) {
        int bought = 0;
        for (UpgradeNode node : nodes) {
            if (this.buyUpgrade(node)) {
                bought++;
            }
        }
        return bought;
    }

    /**
     * Removes {@code node} and every owned node that depends on it ({@link UpgradeTree#removalFor}), and
     * refunds {@link #refundFor} them. Returns {@code false} with no effect for a node it doesn't own, and
     * while a wave is out or once the level is over ({@link UpgradeTree#changesAllowed}).
     */
    boolean downgrade(UpgradeNode node);

    /**
     * Makes {@code member} its cluster's or fork's active one in place of the member owned now, for nothing, carries
     * each follow-up of the old member to its counterpart, for nothing, and sells the rest of what came after the old
     * member ({@link UpgradeTree#switchFor}). Returns {@code false} with no effect unless another member is owned, and
     * while a wave is out.
     */
    boolean switchTo(UpgradeNode member);

    // What it cost, and what it pays back: sold whole, or for the nodes a downgrade or a switch takes away.

    /** What was paid for it and for the upgrades it owns: what a refund gives back a part of. */
    int cost();

    /** What selling it pays back now. */
    Refund sellRefund();

    /** What selling it pays back now, in all. */
    default int getSellPrice() {
        return this.sellRefund().total();
    }

    /** What of it has been used, and so what sells back in full. */
    TowerUse use();

    /**
     * What a downgrade that takes {@code removal} away gives back: what selling would pay less, so that
     * downgrading and then selling pays what selling would have.
     */
    Refund refundFor(UpgradeRemoval removal);

    /** What switching to {@code member} gives back: what selling the upgrades it sells would pay. */
    Refund refundFor(UpgradeSwitch change);

    // How enemies hinder it now: whether they do, how hard, and in which way.

    /** Whether an enemy's disruption weakens this tower right now. */
    boolean isDisrupted();

    /** How hard enemies disrupt it now, from 0 (not at all) to 1; what a look scales by, not a verdict. */
    float disruptionStrength();

    /** Whether a jam over it slows its fire or shortens its reach now. */
    boolean isJammed();

    /** Whether blinding over it makes its hits miss now. */
    boolean isBlinded();

    /** Whether an enemy froze it, so that it neither turns nor acts now. */
    boolean isFrozen();

    /**
     * Ticks since the last turn it began jammed, blinded or frozen, 0 for this one, if that was no more than
     * {@code window} ticks before {@code gameTime}.
     */
    OptionalInt ticksSinceHeld(int gameTime, int window);

    // The moments of its growth the board draws, each stamped with the tick of the tower's turn that saw it. A tower
    // a save brought back was neither placed nor bought anything now.

    /** The last rise of its highest open tier, stamped at the start of the tower's turn. */
    TierRise tierRise();

    /**
     * Ticks since the tower's first turn after it was placed, if that was no more than {@code window} ticks before
     * {@code gameTime}. Empty for a tower a save brought back: it was not placed now.
     */
    OptionalInt ticksSincePlaced(int gameTime, int window);

    /** The last node it bought, stamped at the start of the tower's turn after the purchase; empty for a save's. */
    Optional<NodeBought> nodeBought();

    // Its turn, as the engine runs it: every tower begins it, then each acts or stands down.

    /**
     * Start of the tower's turn: expires its timed statuses and re-reads its disruption, republishing stats only on a
     * change.
     *
     * @return whether its stats or what it gives other towers changed
     */
    boolean beginTick(int gameTime);

    void doTick(int gameTime);

    /**
     * Its turn in place of {@link #doTick} once the level is over: what it has sent or laid already lands and runs out,
     * and it starts nothing.
     */
    void standDown(int gameTime);

    // What the roster drives it through: a wave's two ends and its leaving the board.

    /**
     * Game loop, when the wave's last enemy is gone: ends everything the wave built up in this tower. Its turret
     * keeps its pose and turns to rest over the next ticks.
     */
    void endWave();

    /** Game loop, as a wave starts: {@link #endWave()}, with the turret at rest, so every wave starts alike. */
    void readyForWave();

    /**
     * Detaches this tower on sell or level teardown. A tower that subscribes to anything must
     * unsubscribe here, or it leaks into the next level.
     */
    void doCleanup();

    // What reaches its stats and abilities from outside it.

    /** Recomputes current stats from the towers on the board and this tower's upgrades. */
    void recalculateStats();

    /** Whether it attacks at all, so what speeds its attacks does something. */
    boolean attacks();

    /** Grants this tower {@code status}, as it would grant it to itself. */
    void receiveStatus(TowerStatus status);

    /** The tick a timed status of {@code term} it holds ends, its buff duration counted; empty while it holds none. */
    OptionalInt timedStatusEnd(TowerTerm term);

    /**
     * Makes every ability it owns ready: each bar as if it had earned all a bar holds, each cooldown as if its time had
     * passed. Game loop only.
     */
    void readyAbilities();

    // What the awarder asks of it when a walk ends: whether the walk reached it, and to take the bounty.

    /**
     * Whether a finished walk reached this tower: the mob went live after the tower was built and
     * passed within its range, disruption aside.
     */
    boolean reached(WalkReach walk);

    /** Adds a finished walk's bounty to this tower's XP. */
    void earnXp(int bounty);

    /** Adds the bounty plus {@code bonus} of it to this tower's XP; the fraction XP cannot hold carries to the next. */
    void earnXp(int bounty, float bonus);

    // What a saved game takes from it and gives back to the one rebuilt in its place.

    /** What it carries into the next wave: what it earned, what it was bought for, what of it is used. */
    TowerRecord record();

    /**
     * Takes up {@code tally} and {@code use} in place of its own: for a tower just rebuilt from a saved game. What it
     * was bought for is fixed when it is built, at the saved price, so it is not taken up here.
     */
    void restore(TowerTally tally, TowerUse use);

    // What it has done so far, as a play check reads it.

    /** Total damage that actually landed. */
    long getDamageDealt();

    int getKillCount();
}
