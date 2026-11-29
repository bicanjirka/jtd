package td.fixtures;

import td.tower.ComposedTower;
import td.tower.TowerExperience;
import td.tower.UpgradeHolder;
import td.tower.upgrade.UpgradeState;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

/** What an upgrade tree is asked about, stated outright: nodes owned without buying them, on a tower with no tree. */
public record OwnedUpgrades(UpgradeState upgrades, TowerExperience experience) implements UpgradeHolder {

    /** Owning {@code upgrades} with {@code xp} earned, in {@code world}. */
    public static OwnedUpgrades of(GameWorld world, int xp, UpgradeState upgrades) {
        ComposedTower<FakeTower> earner = FakeTower.offering(world, 0, 0, UpgradeTree.none());
        earner.earnXp(xp);
        return new OwnedUpgrades(upgrades, earner.experience());
    }

    @Override
    public UpgradeTree upgradeTree() {
        return UpgradeTree.none();
    }
}
