package td.tower;

import org.junit.jupiter.api.Test;
import td.fixtures.FakeAbilityMechanic;
import td.fixtures.FakeTower;
import td.fixtures.WorldFixtures;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.upgrade.Mechanic;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

/**
 * How a tower buys a whole path at once, downgrades a node with everything that depends on it, and switches a pick
 * with its follow-ups.
 */
class UpgradeOwnershipTest {

    private static final int PRICE = 10;

    private static final UpgradeNode A1 = UpgradeNode.of("a.1", "A", PRICE);
    private static final UpgradeNode B1 = UpgradeNode.of("b.1", "B", PRICE);
    private static final UpgradeNode A2 = UpgradeNode.of("a.2", "A II", PRICE).inTier(1).after(A1);
    private static final UpgradeNode HASTY = UpgradeNode.of("x.1", "Hasty", PRICE)
            .withProc(Proc.everyNthShot(1, new ProcPayload.GrantStatus(
                    TowerStatus.timed(TowerTerm.HASTE, TowerModifiers.attackSpeed(1f), 1_000))));
    private static final UpgradeTree TREE = UpgradeTree.of(A1, B1, A2, HASTY)
            .withCluster(UpgradeCluster.of("Roots", A1, B1));
    private static final UpgradeNode A_NEXT = UpgradeNode.of("a.next", "A next", PRICE).inTier(1).after(A1);
    private static final UpgradeNode B_NEXT = UpgradeNode.of("b.next", "B next", PRICE).inTier(1).after(B1);
    /** The roots, with a follow-up behind each, the two follow-ups a cluster of their own. */
    private static final UpgradeTree FOLLOWED = UpgradeTree.of(A1, B1, A_NEXT, B_NEXT)
            .withCluster(UpgradeCluster.of("Roots", A1, B1)).withCluster(UpgradeCluster.of("Next", A_NEXT, B_NEXT));

    private final GameWorld context = WorldFixtures.newWorld();

    @Test
    void buyingAPathOwnsEveryStepAndChargesTheirTotal() {
        this.context.economy().startEconomy(1_000, 5);
        ComposedTower<FakeTower> tower = this.tower();
        tower.earnXp(1_000);
        int total = TREE.planPath(A2, tower, this.context).total();

        boolean bought = tower.buyPath(A2);

        assertThat(bought).isTrue();
        assertThat(tower.upgrades().owned()).extracting(UpgradeNode::displayName)
                .containsExactlyInAnyOrder("A", "A II");
        assertThat(this.context.economy().getCredits()).isEqualTo(1_000 - total);
    }

    @Test
    void aPathTheCashDoesNotCoverBuysNothingAndSpendsNothing() {
        ComposedTower<FakeTower> tower = this.tower();
        tower.earnXp(1_000);
        int total = TREE.planPath(A2, tower, this.context).total();
        this.context.economy().startEconomy(total - 1, 5);

        boolean bought = tower.buyPath(A2);

        assertThat(bought).isFalse();
        assertThat(tower.upgrades().owned()).isEmpty();
        assertThat(this.context.economy().getCredits()).isEqualTo(total - 1);
    }

    @Test
    void aPathWithAStepShortOfXpBuysNothingAndSpendsNothing() {
        this.context.economy().startEconomy(1_000, 5);
        ComposedTower<FakeTower> tower = this.tower();

        boolean bought = tower.buyPath(A2);

        assertThat(bought).isFalse();
        assertThat(tower.upgrades().owned()).isEmpty();
        assertThat(this.context.economy().getCredits()).isEqualTo(1_000);
    }

    @Test
    void downgradingANodeRemovesEveryOwnedNodeThatDependsOnIt() {
        ComposedTower<FakeTower> tower = this.towerOwning(A2);

        boolean downgraded = tower.downgrade(A1);

        assertThat(downgraded).isTrue();
        assertThat(tower.upgrades().owned()).isEmpty();
    }

    @Test
    void downgradingAPickReopensItsRival() {
        ComposedTower<FakeTower> tower = this.towerOwning(A1);

        tower.downgrade(A1);

        assertThat(tower.offeredUpgrades()).contains(A1, B1);
    }

    @Test
    void whatATowerOffersFollowsEachPurchaseAndDowngradeAfterBeingAsked() {
        ComposedTower<FakeTower> tower = this.towerOwning();
        List<UpgradeNode> before = tower.offeredUpgrades();

        tower.buyUpgrade(A1);
        List<UpgradeNode> bought = tower.offeredUpgrades();
        tower.downgrade(A1);
        List<UpgradeNode> downgraded = tower.offeredUpgrades();

        assertThat(before).contains(A1, B1).doesNotContain(A2);
        assertThat(bought).contains(A2).doesNotContain(A1, B1);
        assertThat(downgraded).isEqualTo(before);
    }

    @Test
    void aDowngradeRefundsWhatSellingWouldPayLess() {
        ComposedTower<FakeTower> tower = this.towerOwning(A2);
        int sellBefore = tower.getSellPrice();
        int credits = this.context.economy().getCredits();

        tower.downgrade(A1);

        int refund = this.context.economy().getCredits() - credits;
        assertThat(refund).isPositive();
        assertThat(refund + tower.getSellPrice()).isEqualTo(sellBefore);
    }

    @Test
    void downgradingANodeTheTowerDoesNotOwnChangesNothing() {
        ComposedTower<FakeTower> tower = this.towerOwning(A1);
        int credits = this.context.economy().getCredits();

        boolean downgraded = tower.downgrade(A2);

        assertThat(downgraded).isFalse();
        assertThat(tower.upgrades().owned()).containsExactly(A1);
        assertThat(this.context.economy().getCredits()).isEqualTo(credits);
    }

    @Test
    void aStatusARemovedNodeGrantedEndsAtTheTowersNextTurn() {
        ComposedTower<FakeTower> tower = this.towerOwning(HASTY);
        tower.parts().arming().beginShot();
        double hasted = tower.parts().published().stats().attackRate();

        tower.downgrade(HASTY);
        tower.beginTick(1);

        assertThat(hasted).isGreaterThan(1.0);
        assertThat(tower.parts().published().stats().attackRate()).isEqualTo(1.0);
    }

    @Test
    void aSwitchCarriesTheFollowUpForNothingAndLeavesWhatSellingPaysAsItWas() {
        ComposedTower<FakeTower> tower = this.followedTower();
        WorldFixtures.passAWave(this.context);
        tower.buyPath(A_NEXT);
        int credits = this.context.economy().getCredits();
        int sellPrice = tower.getSellPrice();

        boolean switched = tower.switchTo(B1);

        assertThat(switched).isTrue();
        assertThat(tower.upgrades().owned()).containsExactly(B1, B_NEXT);
        assertThat(this.context.economy().getCredits()).isEqualTo(credits);
        assertThat(tower.getSellPrice()).isEqualTo(sellPrice);
    }

    @Test
    void aCarriedFollowUpsMechanicsTakeThePlaceOfTheOnesItReplaces() {
        ComposedTower<FakeTower> tower = this.followedTower();
        tower.buyPath(A_NEXT);

        tower.switchTo(B1);

        assertThat(tower.abilities()).extracting(state -> state.ability().term().title()).containsExactly("Zap");
    }

    /** A tower on the tree with follow-ups, each follow-up bringing an ability, gates waived and money to spare. */
    private ComposedTower<FakeTower> followedTower() {
        this.context.economy().startEconomy(10_000, 5);
        this.context.playtestRules().setUpgradeGatesIgnored(true);
        MechanicCatalogue<Mechanic> mechanics = MechanicCatalogue.of(
                entry(A_NEXT.id(), () -> FakeAbilityMechanic.costing("Bolt", 2)),
                entry(B_NEXT.id(), () -> FakeAbilityMechanic.costing("Zap", 2)));
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, FOLLOWED, mechanics);
        this.context.towers().add(tower);
        return tower;
    }

    /** A tower that bought {@code targets} and their paths, gates waived. */
    private ComposedTower<FakeTower> towerOwning(UpgradeNode... targets) {
        this.context.economy().startEconomy(10_000, 5);
        this.context.playtestRules().setUpgradeGatesIgnored(true);
        ComposedTower<FakeTower> tower = this.tower();
        for (UpgradeNode target : targets) {
            assertThat(tower.buyPath(target)).as(target.displayName()).isTrue();
        }
        return tower;
    }

    private ComposedTower<FakeTower> tower() {
        ComposedTower<FakeTower> tower = FakeTower.offering(this.context, 0, 0, TREE);
        this.context.towers().add(tower);
        return tower;
    }
}
