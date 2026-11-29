package td.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.aerie.AerieTower;
import td.tower.beacon.BeaconTower;
import td.tower.burst.BurstTower;
import td.tower.mortar.MortarTower;
import td.tower.obelisk.ObeliskTower;
import td.tower.scorcher.ScorcherTower;
import td.tower.sniper.SniperTower;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Invariants every real tower's nodes must hold against its stat sheet. */
class TowerStatCatalogueTest {

    private final GameWorld context = WorldFixtures.newWorld();

    private List<Checked> everyTower() {
        List<Checked> towers = new ArrayList<>();
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            towers.add(TowerFixtures.tower(type, this.context, 0, 0).accept(new AsChecked()));
        }
        return towers;
    }

    @Test
    void everyNodeChangesOnlyUniversalStatsOrStatsItsTowerSets() {
        for (Checked tower : this.everyTower()) {
            for (UpgradeNode node : tower.tower().upgradeTree().nodes()) {
                for (TowerStat stat : node.effects().modifiers().stats()) {
                    assertThat(stat.universal() || tower.base().stats().isSet(stat))
                            .as("%s's %s changes %s", tower.tower().getType(), node.displayName(), stat).isTrue();
                }
            }
        }
    }

    @Test
    void everyEmittedStatIsUniversal() {
        for (Checked tower : this.everyTower()) {
            for (UpgradeNode node : tower.tower().upgradeTree().nodes()) {
                assertThat(node.effects().emission().stats())
                        .as("%s's %s emits", tower.tower().getType(), node.displayName())
                        .allMatch(TowerStat::universal);
            }
        }
    }

    @Test
    void everyNodeSaysWhatItDoes() {
        for (Checked tower : this.everyTower()) {
            for (UpgradeNode node : tower.tower().upgradeTree().nodes()) {
                NodeWords words = tower.tower().wordsOf(node);
                assertThat(words.stats().size() + words.sentences().size())
                        .as("%s's %s", tower.tower().getType(), node.displayName()).isPositive();
            }
        }
    }

    @Test
    void everyMechanicSaysWhatItDoes() {
        for (Checked tower : this.everyTower()) {
            for (UpgradeNode node : tower.tower().upgradeTree().nodes()) {
                assertThat(tower.catalogue().describe(node)).as("%s's %s", tower.tower().getType(), node.displayName())
                        .allMatch(text -> !text.isEmpty());
            }
        }
    }

    @Test
    void onlyBaseChainNodesCarryANote() {
        for (Checked tower : this.everyTower()) {
            for (UpgradeNode node : tower.tower().upgradeTree().nodes()) {
                if (!node.id().startsWith("base.")) {
                    assertThat(node.effects().note()).as("%s's %s", tower.tower().getType(), node.displayName()).isEmpty();
                }
            }
        }
    }

    @Test
    void aPassiveTowersNodesCarryNoProcsOrHitBonuses() {
        for (Checked tower : this.everyTower()) {
            if (!tower.passive()) {
                continue;
            }
            for (UpgradeNode node : tower.tower().upgradeTree().nodes()) {
                assertThat(node.effects().procs()).as("%s's %s", tower.tower().getType(), node.displayName()).isEmpty();
                assertThat(node.effects().hitBonuses()).as("%s's %s", tower.tower().getType(), node.displayName()).isEmpty();
            }
        }
    }

    /** What the rules below read of one tower: the tower, its stats as authored and what its kind says of itself. */
    private record Checked(Tower tower, TowerBaseStats base, MechanicCatalogue<? extends Mechanic> catalogue,
                           boolean passive) {

        static Checked of(Tower tower, TowerKind kind, TowerBaseStats base) {
            return new Checked(tower, base, kind.ownedMechanics().catalogue(), kind.isPassive());
        }
    }

    private static final class AsChecked implements TowerVisitor<Checked> {

        @Override
        public Checked visitSniperTower(Tower tower, SniperTower sniper) {
            return Checked.of(tower, sniper, SniperTower.BASE);
        }

        @Override
        public Checked visitBurstTower(Tower tower, BurstTower burst) {
            return Checked.of(tower, burst, BurstTower.BASE);
        }

        @Override
        public Checked visitObeliskTower(Tower tower, ObeliskTower obelisk) {
            return Checked.of(tower, obelisk, ObeliskTower.BASE);
        }

        @Override
        public Checked visitBeaconTower(Tower tower, BeaconTower beacon) {
            return Checked.of(tower, beacon, BeaconTower.BASE);
        }

        @Override
        public Checked visitMortarTower(Tower tower, MortarTower mortar) {
            return Checked.of(tower, mortar, MortarTower.BASE);
        }

        @Override
        public Checked visitAerieTower(Tower tower, AerieTower aerie) {
            return Checked.of(tower, aerie, AerieTower.BASE);
        }

        @Override
        public Checked visitScorcherTower(Tower tower, ScorcherTower scorcher) {
            return Checked.of(tower, scorcher, ScorcherTower.BASE);
        }
    }
}
