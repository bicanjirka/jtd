package td.tower;

/**
 * One tower on the board: everything a tower answers, for what holds whole towers. What uses one part of it takes
 * that part's interface. What one kind of tower holds is reached only through {@link TowerVisitor}.
 */
public interface Tower extends TowerPosition, TowerIdentity, TowerReach, UpgradeHolder, UpgradeOffers, UpgradeBuyer,
        TowerRefunds, SheetSource, TowerHindrance, TowerMoments, TowerTurn, TowerLifecycle, BuffEmitter, BuffReceiver,
        XpEarner, TowerRecordKeeper, DamageReadout, SpellHolder {

    <R> R accept(TowerVisitor<R> visitor);

    /** Whether an enemy froze it, so that it neither turns nor acts now. */
    boolean isFrozen();
}
