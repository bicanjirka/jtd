package td.tower;

import td.tower.upgrade.Mechanic;
import td.tower.upgrade.OwnedMechanics;

/**
 * What one kind of tower brings to the tower it is built into: its turn, its wording, and the answers below. It is
 * handed the parts it uses when it is built and never knows the tower that holds it.
 */
public interface TowerKind extends TowerTurn, KindWording, KindMark {
    /**
     * The mechanics its earned tiers and owned nodes brought, which earning, buying and downgrading keep up to date.
     * The same instance every call.
     */
    OwnedMechanics<? extends Mechanic> ownedMechanics();

    /** What it says about itself on its sheet. */
    TowerSheetContent sheet();

    /**
     * What it gives the towers around it; {@link BuffEmitter#none()} for a kind that gives nothing. Asked once, as the
     * tower is built.
     */
    BuffEmitter emitter();

    /** Whether it never attacks, so it reaches no enemy on the path and earns through the towers it gives to. */
    boolean isPassive();

    /** Visits it as its own kind, with {@code tower}, the tower it is built into. */
    <R> R accept(Tower tower, TowerVisitor<R> visitor);
}
