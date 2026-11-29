package td.tower.upgrade;

import org.junit.jupiter.api.Test;
import td.fixtures.TierTrees;
import td.fixtures.WorldFixtures;
import td.tower.UpgradeHolder;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;
import static td.fixtures.TierTrees.A1;
import static td.fixtures.TierTrees.A2;
import static td.fixtures.TierTrees.A3;
import static td.fixtures.TierTrees.ALL_XP;
import static td.fixtures.TierTrees.B1;
import static td.fixtures.TierTrees.B2;
import static td.fixtures.TierTrees.TOP;
import static td.fixtures.TierTrees.TREE;
import static td.fixtures.TierTrees.towerOwning;

/** How a path to a node is planned: its steps, what stops it and what it locks out. */
class PathPlannerTest {

    private final GameWorld context = WorldFixtures.newWorld();

    @Test
    void aPathGathersTheLineBeforeItsTargetInAnOrderThatCanBeBought() {
        UpgradeHolder tower = towerOwning(this.context, ALL_XP);

        UpgradePath path = TREE.planPath(A3, tower, this.context);

        assertThat(path.steps()).containsExactly(A1, A2, A3);
        assertThat(path.isOpen()).isTrue();
        assertThat(path.total()).isEqualTo(path.steps().stream().mapToInt(UpgradeNode::price).sum());
    }

    @Test
    void aPathSkipsWhatIsOwnedAlready() {
        UpgradePath path = TREE.planPath(A3, towerOwning(this.context, ALL_XP, A1), this.context);

        assertThat(path.steps()).containsExactly(A2, A3);
    }

    @Test
    void theFirstStepShortOfXpBlocksThePath() {
        UpgradePath path = TREE.planPath(A3, towerOwning(this.context, 0), this.context);

        assertThat(path.isOpen()).isFalse();
        assertThat(path.block()).contains(new UpgradePath.Block(A2, UpgradePath.Reason.XP));
    }

    @Test
    void aStepInATierWhoseXpIsShortBlocksThePathAtThatStep() {
        int xp = UpgradeTier.standard().get(1).xp();

        UpgradePath path = TREE.planPath(TOP, towerOwning(this.context, xp, A1), this.context);

        assertThat(path.block()).contains(new UpgradePath.Block(A3, UpgradePath.Reason.XP));
    }

    @Test
    void aPathToAClusterMembersFollowUpMakesThatPick() {
        UpgradePath path = TREE.planPath(B2, towerOwning(this.context, ALL_XP), this.context);

        assertThat(path.steps()).containsExactly(B1, B2);
        assertThat(path.isOpen()).isTrue();
    }

    @Test
    void aChoiceToMakeFirstOffersEveryNodeThatMeetsAnEitherOrRequirement() {
        UpgradeNode either = UpgradeNode.of("either", "Either", 5).inTier(1)
                .withRequires(UpgradeCondition.owns(A1.id()).or(UpgradeCondition.owns(B1.id())));
        UpgradeTree tree = UpgradeTree.of(A1, B1, either).withCluster(TierTrees.ROOTS);

        UpgradePath path = tree.planPath(either, towerOwning(this.context, ALL_XP), this.context);

        assertThat(path.block()).hasValueSatisfying(block -> {
            assertThat(block.reason()).isEqualTo(UpgradePath.Reason.CHOOSE_FIRST);
            assertThat(block.choices()).containsExactlyInAnyOrder(A1, B1);
        });
    }

    @Test
    void aPathNeverMakesAClusterPickOffItsTargetsLine() {
        UpgradeNode afterBoth = UpgradeNode.of("both", "Both", 5).inTier(1).after(A1);
        UpgradeNode lone = UpgradeNode.of("lone.after", "Lone After", 5).inTier(1)
                .withRequires(UpgradeCondition.owns(afterBoth.id()).and(UpgradeCondition.owns(B1.id())));
        UpgradeTree tree = UpgradeTree.of(A1, B1, afterBoth, lone).withCluster(TierTrees.ROOTS);

        UpgradePath path = tree.planPath(lone, towerOwning(this.context, ALL_XP), this.context);

        assertThat(path.block()).contains(new UpgradePath.Block(B1, UpgradePath.Reason.CHOOSE_FIRST));
        assertThat(path.steps()).doesNotContain(B1);
    }

    @Test
    void aPathToANodeTheTowerOwnsIsBlockedAsOwned() {
        UpgradePath path = TREE.planPath(A1, towerOwning(this.context, ALL_XP, A1), this.context);

        assertThat(path.steps()).isEmpty();
        assertThat(path.block()).contains(new UpgradePath.Block(A1, UpgradePath.Reason.OWNED));
    }

    @Test
    void aPathBehindAPickMakesNoPickOfAnotherClusterOnTheWay() {
        UpgradeNode wide = UpgradeNode.of("wide", "Wide", 10).inTier(1).after(A1);
        UpgradeNode narrow = UpgradeNode.of("narrow", "Narrow", 10).inTier(1).after(A1);
        UpgradeNode left = UpgradeNode.of("left", "Left", 5);
        UpgradeNode right = UpgradeNode.of("right", "Right", 5);
        UpgradeNode target = UpgradeNode.of("target", "Target", 5).inTier(2).after(wide).after(left);
        UpgradeTree tree = UpgradeTree.of(A1, B1, wide, narrow, left, right, target).withCluster(TierTrees.ROOTS)
                .withCluster(UpgradeCluster.of("Width", wide, narrow)).withCluster(UpgradeCluster.of("Side", left, right));

        UpgradePath path = tree.planPath(target, towerOwning(this.context, ALL_XP), this.context);

        assertThat(path.steps()).doesNotContain(left);
        assertThat(path.block()).hasValueSatisfying(
                block -> assertThat(block).isEqualTo(new UpgradePath.Block(left, UpgradePath.Reason.CHOOSE_FIRST)));
    }

    @Test
    void aPathToANodeBehindTheOtherPickIsLockedOut() {
        UpgradePath path = TREE.planPath(B2, towerOwning(this.context, ALL_XP, A1), this.context);

        assertThat(path.steps()).isEmpty();
        assertThat(path.block()).contains(new UpgradePath.Block(B2, UpgradePath.Reason.LOCKED_OUT));
    }

    @Test
    void aPathNamesWhatItsPicksLockOut() {
        UpgradePath path = TREE.planPath(A2, towerOwning(this.context, ALL_XP), this.context);

        assertThat(path.locksOut()).containsExactly(B1, B2);
    }
}
