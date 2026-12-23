package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.cell.CellHighlight;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.beacon.BeaconTower;
import td.tower.upgrade.UpgradeNode;
import td.ui.render.TowerLife;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

/** What a tower shows of its life that the player decides on: whether a light reaches it, and whether a tier waits. */
class TowerSpriteFrameBuilderTest {

    private static TowerLife lifeAt(GameWorld world, Tower tower, int gameTime) {
        return lifeAt(world, tower, gameTime, TowerSelection.of(CellHighlight.none(), 1));
    }

    private static TowerLife lifeAt(GameWorld world, Tower tower, int gameTime, TowerSelection selection) {
        TowerSpriteFrameBuilder builder = new TowerSpriteFrameBuilder(world, selection, gameTime, 0.0, 0.0);
        tower.accept(builder);
        return builder.build().getFirst().life();
    }

    @Test
    void aLitTowerIsMarkedLitWhetherOrNotTheBeaconIsSelected() {
        GameWorld world = WorldFixtures.newWorld();
        int scale = world.level().board().scale();
        Tower beacon = TowerFixtures.tower(TowerFactory.Type.BEACON, world, 0, 0);
        Tower lit = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 1, 0);
        int outside = (int) (3 * BeaconTower.RANGE * scale);
        Tower dark = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, outside, 0);
        world.towers().add(beacon);
        world.towers().add(lit);
        world.towers().add(dark);
        TowerSelection onBeacon = TowerSelection.of(CellHighlight.select(beacon.getBoardX() / scale,
                beacon.getBoardY() / scale), scale);

        boolean unselected = lifeAt(world, lit, 0).lit();
        boolean selected = lifeAt(world, lit, 0, onBeacon).lit();

        assertThat(unselected).isTrue();
        assertThat(selected).isTrue();
        assertThat(lifeAt(world, dark, 0).lit()).isFalse();
    }

    @Test
    void aTierItsXpOpenedWaitsUntilTheTowerBuysSomethingInIt() {
        GameWorld world = WorldFixtures.newWorld();
        world.economy().startEconomy(1_000_000, 5);
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 2, 2);
        boolean beforeTheTier = lifeAt(world, tower, 0).tierWaiting();
        tower.earnXp(tower.upgradeTree().tiers().get(1).xp());
        boolean opened = lifeAt(world, tower, 0).tierWaiting();
        UpgradeNode inTheTier = tower.upgradeTree().nodes().stream().filter(node -> node.tier() == 1).findFirst()
                .orElseThrow();

        tower.buyPath(inTheTier);

        assertThat(beforeTheTier).isFalse();
        assertThat(opened).isTrue();
        assertThat(lifeAt(world, tower, 0).tierWaiting()).isFalse();
    }
}
