package td.tower.upgrade;

import org.junit.jupiter.api.Test;
import td.fixtures.TierTrees;
import td.fixtures.WorldFixtures;
import td.tower.UpgradeHolder;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;
import static td.fixtures.TierTrees.A1;
import static td.fixtures.TierTrees.A2;
import static td.fixtures.TierTrees.ALL_XP;
import static td.fixtures.TierTrees.B1;
import static td.fixtures.TierTrees.B2;
import static td.fixtures.TierTrees.LONE;
import static td.fixtures.TierTrees.MID;
import static td.fixtures.TierTrees.TREE;
import static td.fixtures.TierTrees.state;
import static td.fixtures.TierTrees.towerOwning;

/** What a tree says about a state of owned nodes: what is locked out, what a switch or a downgrade takes. */
class UpgradeTreeStateTest {

    private static final UpgradeNode EITHER = UpgradeNode.of("x.1", "X", 10)
            .withRequires(UpgradeCondition.owns(A1.id()).or(UpgradeCondition.owns(B1.id())));
    private static final UpgradeTree WITH_EITHER = UpgradeTree.of(A1, B1, EITHER).withCluster(TierTrees.ROOTS);
    private static final UpgradeNode A_NEXT = UpgradeNode.of("a.next", "A next", 15).inTier(1).after(A1);
    private static final UpgradeNode B_NEXT = UpgradeNode.of("b.next", "B next", 15).inTier(1).after(B1);
    private static final UpgradeNode A_LAST = UpgradeNode.of("a.last", "A last", 20).inTier(2).after(A_NEXT);
    private static final UpgradeNode B_LAST = UpgradeNode.of("b.last", "B last", 20).inTier(2).after(B_NEXT);
    /** The roots, and behind each a line of two follow-ups whose steps form a cluster with the other line's. */
    private static final UpgradeTree FOLLOWED = UpgradeTree.of(A1, B1, LONE, A_NEXT, B_NEXT, A_LAST, B_LAST)
            .withCluster(TierTrees.ROOTS).withCluster(UpgradeCluster.of("Next", A_NEXT, B_NEXT))
            .withCluster(UpgradeCluster.of("Last", A_LAST, B_LAST));

    private final GameWorld context = WorldFixtures.newWorld();

    @Test
    void aPickLocksOutItsRivalAndEveryNodeBehindIt() {
        UpgradeState owned = state(A1);

        assertThat(TREE.isLockedOut(B1, owned)).isTrue();
        assertThat(TREE.isLockedOut(B2, owned)).isTrue();
        assertThat(TREE.isLockedOut(A2, owned)).isFalse();
    }

    @Test
    void aNodeEitherSideOfAnOrOpensStaysOpenWhenOneSideIsLockedOut() {
        assertThat(WITH_EITHER.isLockedOut(EITHER, state(B1))).isFalse();
    }

    @Test
    void whatAPurchaseLocksOutIsWhatItsStateLocksOutThatTheOneBeforeDidNot() {
        assertThat(TREE.newlyLockedOut(state(), state(A1))).containsExactly(B1, B2);
    }

    @Test
    void aConditionIsJudgedOnTheStateItIsGivenRatherThanTheTowersOwn() {
        UpgradeHolder fresh = towerOwning(this.context, 0);

        assertThat(UpgradeCondition.owns(A1.id()).isSatisfied(fresh, state(A1), this.context)).isTrue();
        assertThat(UpgradeCondition.owns(A1.id()).isSatisfied(fresh, this.context)).isFalse();
    }

    @Test
    void aSwitchPutsTheNewMemberInTheOldOnesPlaceAndSellsWhatCameAfterTheOldOne() {
        UpgradeHolder tower = towerOwning(this.context, ALL_XP, A1, A2, MID);

        UpgradeSwitch change = TREE.switchFor(B1, tower, this.context).orElseThrow();

        assertThat(change.from()).isEqualTo(A1);
        assertThat(change.sold()).containsExactly(A2);
        assertThat(change.kept().owned()).containsExactly(B1, MID);
    }

    @Test
    void aForksSidesSwitchAsAClustersMembersDo() {
        UpgradeTree forked = UpgradeTree.of(A1, B1, LONE, A2, B2, MID).withFork(TierTrees.ROOTS);
        UpgradeHolder tower = towerOwning(this.context, ALL_XP, A1, A2, MID);

        UpgradeSwitch change = forked.switchFor(B1, tower, this.context).orElseThrow();

        assertThat(change.sold()).containsExactly(A2);
        assertThat(change.kept().owned()).containsExactly(B1, MID);
        assertThat(forked.isLockedOut(B2, state(A1))).isTrue();
    }

    @Test
    void aSwitchCarriesEveryOwnedFollowUpAlongTheChainToItsCounterpart() {
        UpgradeHolder tower = towerOwning(this.context, ALL_XP, A1, A_NEXT, LONE, A_LAST);

        UpgradeSwitch change = FOLLOWED.switchFor(B1, tower, this.context).orElseThrow();

        assertThat(change.carried()).containsExactly(new UpgradeSwitch.Swap(A_NEXT, B_NEXT),
                new UpgradeSwitch.Swap(A_LAST, B_LAST));
        assertThat(change.sold()).isEmpty();
        assertThat(change.kept().owned()).containsExactly(B1, B_NEXT, LONE, B_LAST);
    }

    @Test
    void aFollowUpTheTowerDoesNotOwnIsNotCarried() {
        UpgradeHolder tower = towerOwning(this.context, ALL_XP, A1, LONE);

        UpgradeSwitch change = FOLLOWED.switchFor(B1, tower, this.context).orElseThrow();

        assertThat(change.carried()).isEmpty();
        assertThat(change.kept().owned()).containsExactly(B1, LONE);
    }

    @Test
    void aFollowUpWhoseClusterHasNoMemberThatHoldsAfterTheSwitchIsSold() {
        UpgradeNode afterLone = UpgradeNode.of("lone.next", "Lone next", 15).inTier(1).after(LONE);
        UpgradeTree tree = UpgradeTree.of(A1, B1, LONE, A_NEXT, afterLone).withCluster(TierTrees.ROOTS)
                .withCluster(UpgradeCluster.of("Next", A_NEXT, afterLone));
        UpgradeHolder tower = towerOwning(this.context, ALL_XP, A1, A_NEXT);

        UpgradeSwitch change = tree.switchFor(B1, tower, this.context).orElseThrow();

        assertThat(change.carried()).isEmpty();
        assertThat(change.sold()).containsExactly(A_NEXT);
        assertThat(change.kept().owned()).containsExactly(B1);
    }

    @Test
    void aSwitchAsksFirstWhenItCarriesOrSellsAnythingButThePick() {
        UpgradeHolder plain = towerOwning(this.context, ALL_XP, A1, LONE);
        UpgradeHolder carrying = towerOwning(this.context, ALL_XP, A1, A_NEXT);
        UpgradeHolder selling = towerOwning(this.context, ALL_XP, A1, A2, MID);

        UpgradeSwitch plainSwitch = FOLLOWED.switchFor(B1, plain, this.context).orElseThrow();
        UpgradeSwitch carryingSwitch = FOLLOWED.switchFor(B1, carrying, this.context).orElseThrow();
        UpgradeSwitch sellingSwitch = TREE.switchFor(B1, selling, this.context).orElseThrow();

        assertThat(plainSwitch.asksFirst()).isFalse();
        assertThat(carryingSwitch.asksFirst()).isTrue();
        assertThat(sellingSwitch.asksFirst()).isTrue();
    }

    @Test
    void thereIsNoSwitchToAMemberWhoseOwnPrerequisiteTheTowerLacks() {
        UpgradeHolder tower = towerOwning(this.context, ALL_XP, A1, A_NEXT);

        assertThat(FOLLOWED.switchFor(B_NEXT, tower, this.context)).isEmpty();
    }

    @Test
    void thereIsNoSwitchToAMemberOfAClusterTheTowerHasNoPickIn() {
        UpgradeHolder tower = towerOwning(this.context, ALL_XP, LONE);

        assertThat(TREE.switchFor(B1, tower, this.context)).isEmpty();
        assertThat(TREE.switchFor(LONE, tower, this.context)).isEmpty();
    }
}
