package td.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeTower;
import td.fixtures.WorldFixtures;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class NodeBoughtTest {

    private static final UpgradeNode PLAIN = UpgradeNode.of("plain", "Plain", 10);
    private static final UpgradeNode LEFT = UpgradeNode.of("left", "Left", 10);
    private static final UpgradeNode RIGHT = UpgradeNode.of("right", "Right", 10);
    private static final UpgradeTree TREE = UpgradeTree.of(PLAIN, LEFT, RIGHT)
            .withCluster(UpgradeCluster.of("Ways", LEFT, RIGHT));

    private final GameWorld context = WorldFixtures.newWorld();

    private ComposedTower<FakeTower> aTowerWithCredits() {
        this.context.economy().startEconomy(1000, 5);
        return FakeTower.offering(this.context, 0, 0, TREE);
    }

    @Test
    void aBoughtNodeIsStampedOnTheTowersNextTurn() {
        ComposedTower<FakeTower> tower = this.aTowerWithCredits();
        tower.beginTick(10);
        tower.buyUpgrade(PLAIN);

        Optional<NodeBought> beforeItsTurn = tower.nodeBought();
        tower.beginTick(11);
        tower.beginTick(12);

        assertThat(beforeItsTurn).isEmpty();
        assertThat(tower.nodeBought()).contains(new NodeBought(PLAIN, NodeBought.Kind.NODE, 11));
    }

    @Test
    void aRestoredTowerReportsNoBoughtNode() {
        ComposedTower<FakeTower> tower = this.aTowerWithCredits();
        tower.buyUpgrade(PLAIN);

        tower.restore(tower.record().tally(), tower.record().use());
        tower.beginTick(10);

        assertThat(tower.nodeBought()).isEmpty();
    }

    @Test
    void aPickIsToldFromAPlainNode() {
        ComposedTower<FakeTower> tower = this.aTowerWithCredits();
        tower.beginTick(10);
        tower.buyUpgrade(PLAIN);
        tower.beginTick(11);
        Optional<NodeBought> plain = tower.nodeBought();

        tower.buyUpgrade(LEFT);
        tower.beginTick(12);

        assertThat(plain).map(NodeBought::kind).contains(NodeBought.Kind.NODE);
        assertThat(tower.nodeBought()).map(NodeBought::kind).contains(NodeBought.Kind.PICK);
    }
}
