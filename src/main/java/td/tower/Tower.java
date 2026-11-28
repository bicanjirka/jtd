package td.tower;

import td.enemy.EnemyWalk;
import td.stat.StatModifiers;
import td.tower.ability.AbilityState;

import java.util.List;
import java.util.OptionalInt;

/**
 * One tower on the board: everything a tower answers, for what holds whole towers. What uses one part of it takes
 * that part's interface. Concrete types are reached only through {@link TowerVisitor}.
 */
public interface Tower extends TowerPosition, TowerIdentity, TowerReach, UpgradeHolder, UpgradeOffers, UpgradeBuyer, TowerRefunds {
    void doTick(int gameTime);

    /**
     * Game loop, when the wave's last enemy is gone: ends everything the wave built up in this tower. Its turret
     * keeps its pose and turns to rest over the next ticks.
     */
    void endWave();

    /** Game loop, as a wave starts: {@link #endWave()}, with the turret at rest, so every wave starts alike. */
    void readyForWave();

    /**
     * Start of the tower's turn: expires its timed statuses and re-reads its disruption, republishing stats only on a
     * change.
     *
     * @return whether this tower republished its stats
     */
    boolean beginTick(int gameTime);

    /** Whether an enemy's disruption weakens this tower right now. */
    boolean isDisrupted();

    <R> R accept(TowerVisitor<R> visitor);

    /** What the info panel shows: stats as authored and now, behaviours, kills, damage and upgrades. */
    TowerInspection inspect();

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

    /**
     * Detaches this tower on sell or level teardown. A tower that subscribes to anything must
     * unsubscribe here, or it leaks into the next level.
     */
    void doCleanup();

    /** Total damage that actually landed. */
    long getDamageDealt();

    /** The last rise of its highest open tier, stamped at the start of the tower's turn. */
    TierRise tierRise();

    /**
     * Ticks since the tower's first turn after it was placed, if that was no more than {@code window} ticks before
     * {@code gameTime}. Empty for a tower a save brought back: it was not placed now.
     */
    OptionalInt ticksSincePlaced(int gameTime, int window);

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

    /**
     * Every buff and debuff this tower carries now, buffs first, and how far each counting node it owns is toward its
     * next go, worked out together. Game loop only.
     */
    default FightReadout liveReadout() {
        return FightReadout.none();
    }

    /** Every effect this tower puts on enemies or gives towers, with what applies it. Game loop only. */
    default List<AppliedEffect> applies() {
        return List.of();
    }

    /** Every ability it owns, in the order they were bought, each with its bar. Game loop only. */
    default List<AbilityState> abilities() {
        return List.of();
    }
}
