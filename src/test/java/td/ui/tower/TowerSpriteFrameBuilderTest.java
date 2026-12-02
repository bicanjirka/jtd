package td.ui.tower;

import org.junit.jupiter.api.Test;
import td.cell.CellHighlight;
import td.fixtures.TowerFixtures;
import td.fixtures.UpgradePaths;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionAura;
import td.tower.ComposedTower;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.beacon.BeaconTower;
import td.tower.upgrade.UpgradeNode;
import td.ui.render.TowerLife;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

/** What a tower shows of its life: whether a wave runs, and how hard it is jammed, are figures the player reads off it. */
class TowerSpriteFrameBuilderTest {

    /** Long past any tower's waking or falling asleep. */
    private static final int LONG_AFTER = 300;

    private static TowerLife lifeAt(GameWorld world, Tower tower, int gameTime) {
        return lifeAt(world, tower, gameTime, TowerSelection.none());
    }

    private static TowerLife lifeAt(GameWorld world, Tower tower, int gameTime, TowerSelection selection) {
        TowerSpriteFrameBuilder builder = new TowerSpriteFrameBuilder(world, selection, gameTime, 0.0, 0.0);
        tower.accept(builder);
        return builder.build().getFirst().life();
    }

    @Test
    void aTowerSleepsBetweenWavesAndWakesWhenOneStarts() {
        GameWorld world = WorldFixtures.newWorld();
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 2, 2);
        world.waves().announce(0);
        world.waves().ended(10);
        float between = lifeAt(world, tower, 10 + LONG_AFTER).wake();

        world.waves().announce(1000);
        float during = lifeAt(world, tower, 1000 + LONG_AFTER).wake();

        assertThat(between).isZero();
        assertThat(during).isEqualTo(1f);
    }

    @Test
    void aTowerPlacedMidWaveIsAwake() {
        GameWorld world = WorldFixtures.newWorld();
        world.waves().announce(0);

        Tower placed = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 2, 2);

        assertThat(lifeAt(world, placed, LONG_AFTER).wake()).isEqualTo(1f);
    }

    @Test
    void aJammedTowerIsDrainedByHowHardItIsJammed() {
        GameWorld world = WorldFixtures.newWorld();
        Tower jammed = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 0, 0);
        Tower clear = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 10, 10);
        world.disruptions().add(jammed.getX(), jammed.getY(), new DisruptionAura(0.625f, 0.3f, 0.2f), 32f);
        jammed.beginTick(0);
        clear.beginTick(0);

        float drained = lifeAt(world, jammed, 0).drained();

        assertThat(drained).isPositive().isEqualTo(jammed.disruptionStrength());
        assertThat(lifeAt(world, clear, 0).drained()).isZero();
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

    @Test
    void theApprenticeIsMarkedTaughtOnlyWhileItsMentorLightsIt() {
        GameWorld world = WorldFixtures.newWorld();
        int outside = (int) (3 * BeaconTower.RANGE * world.level().board().scale());
        ComposedTower<BeaconTower> beacon = TowerFixtures.beacon(world, 0, 0);
        Tower veteran = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 1, 0);
        Tower novice = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 0, 1);
        Tower dark = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, outside, 0);
        world.towers().add(beacon);
        world.towers().add(veteran);
        world.towers().add(novice);
        world.towers().add(dark);
        veteran.earnXp(50);
        boolean beforeMentor = lifeAt(world, novice, 0).taught();

        UpgradePaths.buy(beacon, world, "Mentor");

        assertThat(beforeMentor).isFalse();
        assertThat(lifeAt(world, novice, 0).taught()).isTrue();
        assertThat(lifeAt(world, veteran, 0).taught()).isFalse();
        assertThat(lifeAt(world, dark, 0).taught()).isFalse();
    }
}
