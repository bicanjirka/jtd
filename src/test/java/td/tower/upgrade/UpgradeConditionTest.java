package td.tower.upgrade;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.world.GameWorld;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static td.fixtures.TierTrees.state;

class UpgradeConditionTest {

    private static final UpgradeNode NODE_A = UpgradeNode.of("a", "A", 10);
    private static final UpgradeNode NODE_B = UpgradeNode.of("b", "B", 10);
    private static final UpgradeCondition A = UpgradeCondition.owns("a");
    private static final UpgradeCondition B = UpgradeCondition.owns("b");
    private static final UpgradeCondition C = UpgradeCondition.owns("c");

    @Test
    void alwaysIsSatisfiedRegardlessOfTowerOrContextState() {
        GameWorld context = WorldFixtures.newWorld();
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 0, 0);

        assertThat(UpgradeCondition.always().isSatisfied(tower, context)).isTrue();
    }

    @Test
    void bothSidesOfAnAndMustBeMet() {
        GameWorld context = WorldFixtures.newWorld();
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 0, 0);
        UpgradeCondition both = A.and(B);

        assertThat(both.isSatisfied(tower, state(), context)).isFalse();
        assertThat(both.isSatisfied(tower, state(NODE_A), context)).isFalse();
        assertThat(both.isSatisfied(tower, state(NODE_A, NODE_B), context)).isTrue();
        assertThat(both.requiredNodes()).containsExactlyInAnyOrder("a", "b");
    }

    @Test
    void anOrRequiresAndMissesOnlyItsSideWithFewerNodesWhicheverSideThatIs() {
        GameWorld context = WorldFixtures.newWorld();
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, context, 0, 0);
        UpgradeCondition shortFirst = A.or(B.and(C));
        UpgradeCondition shortLast = B.and(C).or(A);

        assertThat(shortFirst.requiredNodes()).isEqualTo(Set.of("a"));
        assertThat(shortLast.requiredNodes()).isEqualTo(Set.of("a"));
        assertThat(shortFirst.missingNodes(tower, state(), context)).isEqualTo(Set.of("a"));
        assertThat(shortLast.missingNodes(tower, state(), context)).isEqualTo(Set.of("a"));
    }

    @Test
    void anOrIsLockedOutOnlyWhenBothSidesAreAndAnAndWhenEitherIs() {
        assertThat(A.or(B).lockedOut("a"::equals)).isFalse();
        assertThat(A.or(B).lockedOut(_ -> true)).isTrue();
        assertThat(A.and(B).lockedOut("b"::equals)).isTrue();
        assertThat(A.and(B).lockedOut(_ -> false)).isFalse();
    }
}
