package td.tower;

import td.enemy.EnemyWalk;
import td.stat.StatModifiers;

import java.util.List;

/**
 * One tower on the board: everything a tower answers, for what holds whole towers. What uses one part of it takes
 * that part's interface. Concrete types are reached only through {@link TowerVisitor}.
 */
public interface Tower extends TowerPosition, TowerIdentity, TowerReach, UpgradeHolder, UpgradeOffers, UpgradeBuyer, TowerRefunds, SheetSource, TowerAppearance, TowerLifecycle {
    /**
     * What this tower gives {@code other}, or {@link StatModifiers#none()}. Buffs are computed from
     * where towers stand, never stored.
     */
    StatModifiers<TowerStat> buffFor(Tower other);

    /**
     * Whether {@link #buffFor}, {@link #xpBonusFor} or {@link #xpSharedWith} can give anything, so a change to this
     * tower's own stats can change what others receive.
     */
    default boolean emitsBuffs() {
        return false;
    }

    /** Grants this tower {@code status}, as it would grant it to itself. */
    void receiveStatus(TowerStatus status);

    /** Recomputes current stats from the towers on the board and this tower's upgrades. */
    void recalculateStats();

    /** Total damage that actually landed. */
    long getDamageDealt();

    /** Adds a finished walk's bounty to this tower's XP. */
    void earnXp(int bounty);

    /** Adds the bounty plus {@code bonus} of it to this tower's XP; the fraction XP cannot hold carries to the next. */
    void earnXp(int bounty, float bonus);

    /**
     * The share of a bounty this tower adds to the XP {@code earner} earns from it, derived from where
     * towers stand like a buff. Nothing by default, and nothing from a tower that does not {@link #emitsBuffs}.
     */
    default float xpBonusFor(Tower earner) {
        return 0f;
    }

    /**
     * The towers this one makes earn what {@code earners} earn, besides them. None by default, and none from a
     * tower that does not {@link #emitsBuffs}.
     */
    default List<Tower> xpSharedWith(List<Tower> earners) {
        return List.of();
    }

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
