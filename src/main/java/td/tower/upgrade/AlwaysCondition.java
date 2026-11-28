package td.tower.upgrade;

import td.tower.UpgradeHolder;
import td.world.GameWorld;

/** The identity for {@link UpgradeCondition#and}: always satisfied. */
final class AlwaysCondition implements UpgradeCondition {

    static final UpgradeCondition INSTANCE = new AlwaysCondition();

    private AlwaysCondition() {
    }

    @Override
    public boolean isSatisfied(UpgradeHolder tower, UpgradeState owned, GameWorld context) {
        return true;
    }

    @Override
    public UpgradeCondition and(UpgradeCondition other) {
        return other;
    }
}
