package td.tower;

/**
 * One tower on the board: everything a tower answers, for what holds whole towers. What uses one part of it takes
 * that part's interface. What one kind of tower holds is reached only through {@link TowerVisitor}.
 */
public interface Tower extends TowerPosition, TowerIdentity, TowerReach, UpgradeHolder, UpgradeOffers, UpgradeBuyer,
        TowerRefunds, SheetSource, TowerAppearance, TowerHindrance, TowerMoments, TowerTurn, TowerLifecycle, BuffEmitter, BuffReceiver,
        XpEarner, TowerRecordKeeper, DamageReadout, SpellHolder {
}
