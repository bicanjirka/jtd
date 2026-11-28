package td.tower;

import td.enemy.EnemyWalk;


/**
 * One tower on the board: everything a tower answers, for what holds whole towers. What uses one part of it takes
 * that part's interface. Concrete types are reached only through {@link TowerVisitor}.
 */
public interface Tower extends TowerPosition, TowerIdentity, TowerReach, UpgradeHolder, UpgradeOffers, UpgradeBuyer, TowerRefunds, SheetSource, TowerAppearance, TowerLifecycle, BuffEmitter, BuffReceiver {
    /** Total damage that actually landed. */
    long getDamageDealt();

    /** Adds a finished walk's bounty to this tower's XP. */
    void earnXp(int bounty);

    /** Adds the bounty plus {@code bonus} of it to this tower's XP; the fraction XP cannot hold carries to the next. */
    void earnXp(int bounty, float bonus);

    /**
     * Whether a finished walk reached this tower: the mob went live after the tower was built and
     * passed within its range, disruption aside.
     */
    boolean reached(EnemyWalk walk);

    int getKillCount();

    /** What it carries into the next wave: what it earned, what it was bought for, what of it is used. */
    TowerRecord record();

    /**
     * Takes up {@code record} in place of its own: for a tower just rebuilt from a saved game. What it was bought for
     * is fixed when it is built, so a rebuilt tower is built at the saved price and the record's is not read here.
     */
    void restore(TowerRecord record);
}
