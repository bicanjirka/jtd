package td.tower.upgrade;

import org.junit.jupiter.api.Test;
import td.fixtures.OwnedUpgrades;
import td.fixtures.TierTrees;
import td.fixtures.WorldFixtures;
import td.tower.TowerModifiers;
import td.tower.UpgradeHolder;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static td.fixtures.TierTrees.A1;
import static td.fixtures.TierTrees.A2;
import static td.fixtures.TierTrees.A3;
import static td.fixtures.TierTrees.B1;
import static td.fixtures.TierTrees.B2;
import static td.fixtures.TierTrees.LONE;
import static td.fixtures.TierTrees.MID;
import static td.fixtures.TierTrees.S1;
import static td.fixtures.TierTrees.S2;
import static td.fixtures.TierTrees.TREE;
import static td.fixtures.TierTrees.towerOwning;

class UpgradeTreeTest {

    /** Tier I gives a bonus, tier II holds a node and gives nothing, tier III neither gives nor holds a node. */
    private static final List<UpgradeTier> EMPTY_ON_TOP = List.of(UpgradeTier.open(),
            UpgradeTier.gated(60).withBonus(TowerModifiers.range(1f)), UpgradeTier.gated(120), UpgradeTier.gated(500));
    private static final UpgradeTree WITH_AN_EMPTY_TOP = UpgradeTree.of(A1, UpgradeNode.of("late", "Late", 5).inTier(2))
            .withTiers(EMPTY_ON_TOP);

    private final GameWorld context = WorldFixtures.newWorld();

    @Test
    void aNewTowerIsOfferedTierZeroAndNothingAbove() {
        UpgradeHolder tower = towerOwning(this.context, 0);

        assertThat(TREE.offered(tower, this.context)).containsExactly(A1, B1, LONE);
    }

    @Test
    void aFreeTierOpensByItselfOnceItsXpIsMet() {
        int xp = UpgradeTier.standard().get(2).xp();
        UpgradeHolder before = towerOwning(this.context, xp - 1, A1, A2);
        UpgradeHolder after = towerOwning(this.context, xp, A1, A2);

        assertThat(TREE.isOpen(2, before, this.context)).isFalse();
        assertThat(TREE.isOpen(2, after, this.context)).isTrue();
        assertThat(TREE.offered(after, this.context)).contains(A3, S1, S2);
    }

    @Test
    void ignoredGatesWaiveTheXp() {
        this.context.playtestRules().setUpgradeGatesIgnored(true);
        UpgradeHolder tower = towerOwning(this.context, 0, A1);

        assertThat(TREE.offered(tower, this.context)).contains(A2, MID);
    }

    @Test
    void owningAClusterMemberTakesTheOtherOutOfTheOffer() {
        UpgradeHolder tower = towerOwning(this.context, 0, A1);

        assertThat(TREE.offered(tower, this.context)).containsExactly(LONE);
        assertThat(TREE.isLockedOut(B1, tower.upgrades())).isTrue();
    }

    @Test
    void aNodeBehindAClusterMemberTheTowerDidNotPickIsHidden() {
        UpgradeState owned = TierTrees.state(A1);

        assertThat(TREE.isHidden(B2, owned)).isTrue();
        assertThat(TREE.isHidden(A2, owned)).isFalse();
        assertThat(TREE.branchOf(B2)).contains(B1);
    }

    @Test
    void orReconvergesFromEitherBranch() {
        UpgradeCondition reachableFromEither = UpgradeCondition.owns(A1.id()).or(UpgradeCondition.owns(B1.id()));
        UpgradeHolder viaA = OwnedUpgrades.of(this.context, 0, UpgradeState.none().with(A1));
        UpgradeHolder viaB = OwnedUpgrades.of(this.context, 0, UpgradeState.none().with(B1));
        UpgradeHolder viaNeither = OwnedUpgrades.of(this.context, 0, UpgradeState.none());

        assertThat(reachableFromEither.isSatisfied(viaA, this.context)).isTrue();
        assertThat(reachableFromEither.isSatisfied(viaB, this.context)).isTrue();
        assertThat(reachableFromEither.isSatisfied(viaNeither, this.context)).isFalse();
    }

    @Test
    void aTreeWithADuplicateNodeIdIsRejected() {
        UpgradeNode duplicate = UpgradeNode.of(A1.id(), "Also A", 5);

        assertThatThrownBy(() -> UpgradeTree.of(A1, duplicate)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aTreeWithANodeAboveItsTopTierIsRejected() {
        UpgradeNode high = UpgradeNode.of("high", "High", 5).inTier(UpgradeTier.standard().size());

        assertThatThrownBy(() -> UpgradeTree.of(high)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("high");
    }

    @Test
    void aTierZeroThatGivesHasANodeOfItsOwnHeldFromNoXp() {
        UpgradeTier based = UpgradeTier.open().withBonus(TowerModifiers.damage(1f));
        UpgradeTree tree = UpgradeTree.of(A1).withTiers(List.of(based, UpgradeTier.gated(60)));

        UpgradeNode own = tree.tierNodeOf(0).orElseThrow();

        assertThat(tree.isGranted(own)).isTrue();
        assertThat(tree.earnedTierNodes(0)).containsExactly(own);
        assertThat(tree.heldModifiers(0, UpgradeState.none())).isEqualTo(based.bonus());
    }

    @Test
    void aNodeThatComesAfterANodeInAHigherTierIsRejected() {
        UpgradeNode early = UpgradeNode.of("early", "Early", 5).after(MID);

        assertThatThrownBy(() -> UpgradeTree.of(MID, early)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("early");
    }

    @Test
    void aClusterWhoseMembersDifferInPriceIsRejected() {
        UpgradeNode dear = UpgradeNode.of("dear", "Dear", LONE.price() + 1);

        assertThatThrownBy(() -> UpgradeTree.of(LONE, dear).withCluster(UpgradeCluster.of("Pair", LONE, dear)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aTreeWhoseNodesRequireEachOtherIsRejected() {
        UpgradeNode first = UpgradeNode.of("loop.a", "Loop A", 10).withRequires(UpgradeCondition.owns("loop.b"));
        UpgradeNode second = UpgradeNode.of("loop.b", "Loop B", 10)
                .withRequires(UpgradeCondition.owns(LONE.id()).and(UpgradeCondition.owns(first.id())));

        assertThatThrownBy(() -> UpgradeTree.of(LONE, first, second)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("loop.a");
    }

    @Test
    void aTreeWhoseNodesRequireEachOtherThroughTheDearerSideOfAnOrIsRejected() {
        UpgradeNode first = UpgradeNode.of("loop.a", "Loop A", 10).withRequires(UpgradeCondition.owns(LONE.id())
                .or(UpgradeCondition.owns(A1.id()).and(UpgradeCondition.owns("loop.b"))));
        UpgradeNode second = UpgradeNode.of("loop.b", "Loop B", 10).withRequires(UpgradeCondition.owns(first.id()));

        assertThatThrownBy(() -> UpgradeTree.of(A1, LONE, first, second)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("loop.a");
    }

    @Test
    void anOwnedNodeIsNeverOfferedAgain() {
        UpgradeHolder tower = towerOwning(this.context, 0, LONE);

        assertThat(TREE.offered(tower, this.context)).doesNotContain(LONE);
    }

    @Test
    void noTierAboveTheTopIsOpenWhateverTheXp() {
        int tiers = UpgradeTier.standard().size();
        UpgradeHolder tower = towerOwning(this.context, TierTrees.ALL_XP);

        assertThat(TREE.xpMet(tiers - 1, tower, this.context)).isTrue();
        assertThat(TREE.xpMet(tiers, tower, this.context)).isFalse();
    }

    @Test
    void aBoughtNodeIsHeldOnlyOnceItIsOwned() {
        assertThat(TREE.isHeld(A1, TierTrees.ALL_XP, TierTrees.state())).isFalse();
        assertThat(TREE.isHeld(A1, TierTrees.ALL_XP, TierTrees.state(A1))).isTrue();
    }

    @Test
    void everyTierHasANodeIdOfItsOwn() {
        assertThat(UpgradeTree.tierNodeId(1)).isNotEqualTo(UpgradeTree.tierNodeId(2));
    }

    @Test
    void aNodeInAClusterOfLaterTiersIsAMemberLikeAnyOther() {
        assertThat(TREE.clusterOf(S2)).contains(TierTrees.SPECIALS);
        assertThat(TREE.clusterOf(A2)).isEmpty();
    }

    @Test
    void aTierThatGivesNothingHasNoNodeOfItsOwn() {
        assertThat(WITH_AN_EMPTY_TOP.tierNodeOf(1)).isPresent();
        assertThat(WITH_AN_EMPTY_TOP.tierNodeOf(2)).isEmpty();
        assertThat(WITH_AN_EMPTY_TOP.tierNodeOf(3)).isEmpty();
    }

    @Test
    void xpPastTheLastGateOpensTheLastTier() {
        int last = EMPTY_ON_TOP.size() - 1;
        UpgradeHolder tower = towerOwning(this.context, EMPTY_ON_TOP.getLast().xp() + 1);

        assertThat(WITH_AN_EMPTY_TOP.highestOpenTier(tower, this.context)).isEqualTo(last);
        assertThat(WITH_AN_EMPTY_TOP.tiersEarned(tower.experience().xp())).isEqualTo(last);
    }

    @Test
    void theLastGivingTierIsTheHighestThatGivesOrHoldsANode() {
        UpgradeTree bonusOnTop = UpgradeTree.of(A1).withTiers(List.of(UpgradeTier.open(), UpgradeTier.gated(60),
                UpgradeTier.gated(120).withBonus(TowerModifiers.range(1f)), UpgradeTier.gated(500)));

        assertThat(WITH_AN_EMPTY_TOP.lastGivingTier()).isEqualTo(2);
        assertThat(bonusOnTop.lastGivingTier()).isEqualTo(2);
    }
}
