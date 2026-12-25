package td.balance;

import org.junit.jupiter.api.Test;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Which builds the bench reads off a tower's tree. */
class BenchBuildsTest {

    private static final UpgradeNode A1 = UpgradeNode.of("a.1", "A", 10);
    private static final UpgradeNode B1 = UpgradeNode.of("b.1", "B", 10);
    private static final UpgradeNode A_NEXT = UpgradeNode.of("a.next", "A next", 15).inTier(1).after(A1);
    private static final UpgradeNode B_NEXT = UpgradeNode.of("b.next", "B next", 15).inTier(1).after(B1);
    private static final UpgradeNode A_LAST = UpgradeNode.of("a.last", "A last", 20).inTier(2).after(A_NEXT);
    private static final UpgradeNode B_LAST = UpgradeNode.of("b.last", "B last", 20).inTier(2).after(B_NEXT);
    private static final UpgradeCluster ROOTS = UpgradeCluster.of("Roots", A1, B1);
    private static final UpgradeCluster NEXT = UpgradeCluster.of("Next", A_NEXT, B_NEXT);
    private static final UpgradeCluster LAST = UpgradeCluster.of("Last", A_LAST, B_LAST);
    /** The roots, and behind each a chain of two follow-ups whose steps form a cluster with the other chain's. */
    private static final UpgradeTree FOLLOWED = UpgradeTree.of(A1, B1, A_NEXT, B_NEXT, A_LAST, B_LAST)
            .withCluster(ROOTS).withCluster(NEXT).withCluster(LAST);
    /** Read as the class loads: the first reading loads the game and every tower, which no one case's time limit is for. */
    private static final Map<TowerFactory.Type, List<BenchBuilds.Build>> BUILDS = Arrays.stream(TowerFactory.Type.values())
            .collect(Collectors.toMap(Function.identity(), BenchBuilds::of));

    @Test
    void aWholeBuildTakesEachFollowUpWithTheMemberItSitsBehindAndNeverOnItsOwn() {
        List<Map<UpgradeCluster, String>> pickings = BenchBuilds.pickings(FOLLOWED);

        List<List<String>> taken = pickings.stream().map(picking -> BenchBuilds.followed(FOLLOWED, picking))
                .map(picks -> List.of(picks.get(ROOTS), picks.get(NEXT), picks.get(LAST))).toList();

        assertThat(pickings).containsExactly(Map.of(), Map.of(ROOTS, B1.id()));
        assertThat(taken).containsExactly(List.of(A1.id(), A_NEXT.id(), A_LAST.id()),
                List.of(B1.id(), B_NEXT.id(), B_LAST.id()));
    }

    @Test
    void everyNodeOfEveryTowerIsWeighedAloneInItsTierAndInTheWholeTree() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            List<BenchBuilds.Build> builds = BUILDS.get(type);

            for (UpgradeNode node : TowerFixtures.tower(type, WorldFixtures.newWorld(), 0, 0).upgradeTree().nodes()) {
                List<String> roles = BenchBuilds.STRATEGY_ONLY.contains(node.id()) ? List.of(BenchBuilds.LINE)
                        : List.of(BenchBuilds.LINE, BenchBuilds.WITHOUT, BenchBuilds.WITHOUT_AT_TOP);
                for (String role : roles) {
                    assertThat(builds).filteredOn(build -> build.role().equals(role) && build.node().equals(node.id())).as(role + " " + node.id()).isNotEmpty();
                }
            }
        }
    }

    @Test
    void aBuildIsSetAgainstABuildOfTheSameTowerThatDiffersByTheNodeItWeighs() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            List<BenchBuilds.Build> builds = BUILDS.get(type);
            Set<String> labels = builds.stream().map(BenchBuilds.Build::label).collect(Collectors.toSet());

            for (BenchBuilds.Build build : builds) {
                if (build.versus().isEmpty()) {
                    continue;
                }
                BenchBuilds.Build against = builds.stream()
                        .filter(other -> other.label().equals(build.versus())).findFirst().orElseThrow();
                boolean owns = build.role().equals(BenchBuilds.LINE);
                assertThat(labels).as(build.label()).contains(build.versus());
                assertThat(build.owned().contains(build.node())).as(build.label()).isEqualTo(owns);
                assertThat(against.owned().contains(build.node())).as(build.label()).isEqualTo(!owns);
            }
        }
    }

    @Test
    void aBuildStandsAtTheXpOfItsTierAsDoesTheBuildItIsSetAgainst() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            List<BenchBuilds.Build> builds = BUILDS.get(type);
            UpgradeTree tree = BenchLane.treeOf(type);

            for (BenchBuilds.Build build : builds) {
                if (build.versus().isEmpty() || build.role().equals(BenchBuilds.WITHOUT_AT_TOP)) {
                    continue;
                }
                int tier = tree.node(build.node()).orElseThrow().tier();
                BenchBuilds.Build against = builds.stream()
                        .filter(other -> other.label().equals(build.versus())).findFirst().orElseThrow();
                assertThat(build.xp()).as(build.label()).isEqualTo(tree.tiers().get(tier).xp());
                assertThat(against.xp()).as(build.label()).isEqualTo(build.xp());
            }
        }
    }

    @Test
    void buildsAreRaisedOnlyToTheLastTierThatGives() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            List<BenchBuilds.Build> builds = BUILDS.get(type);
            UpgradeTree tree = BenchLane.treeOf(type);
            List<BenchBuilds.Build> raisable = builds.stream()
                    .filter(build -> build.role().equals(BenchBuilds.BARE) || build.role().equals(BenchBuilds.FULL)).toList();

            for (BenchBuilds.Build build : raisable) {
                int own = build.role().equals(BenchBuilds.BARE) ? 0
                        : tree.tiers().indexOf(tree.tiers().stream().filter(tier -> tier.xp() == build.xp()).findFirst()
                        .orElseThrow());
                for (int tier = own + 1; tier <= tree.lastGivingTier(); tier++) {
                    String label = build.label() + BenchBuilds.AT + tier;
                    BenchBuilds.Build raised = builds.stream().filter(other -> other.label().equals(label)).findFirst()
                            .orElseThrow();
                    assertThat(raised.role()).as(label).isEqualTo(BenchBuilds.RAISED);
                    assertThat(raised.owned()).as(label).isEqualTo(build.owned());
                    assertThat(raised.xp()).as(label).isEqualTo(tree.tiers().get(tier).xp());
                }
                assertThat(builds).as(build.label()).noneMatch(other -> other.label().equals(
                        build.label() + BenchBuilds.AT + (tree.lastGivingTier() + 1)));
            }
        }
    }

    @Test
    void theClimbToEveryWayOfBuyingATowerWholeStartsBareAndBuysEachTierInTurnUpToIt() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            List<BenchBuilds.Build> builds = BUILDS.get(type);
            UpgradeTree tree = TowerFixtures.tower(type, WorldFixtures.newWorld(), 0, 0).upgradeTree();

            for (BenchBuilds.Build top : BenchBuilds.tops(builds)) {
                List<BenchBuilds.Build> climb = BenchBuilds.climbTo(builds, top);

                assertThat(climb).as(top.label()).hasSize(tree.lastGivingTier() + 2);
                assertThat(climb.getFirst().role()).isEqualTo(BenchBuilds.BARE);
                assertThat(climb.getLast()).isEqualTo(top);
                for (int tier = 0; tier <= tree.lastGivingTier(); tier++) {
                    BenchBuilds.Build whole = climb.get(tier + 1);
                    assertThat(whole.xp()).as(whole.label()).isEqualTo(tree.tiers().get(tier).xp());
                    assertThat(whole.owned()).as(whole.label()).containsAll(climb.get(tier).owned());
                }
            }
        }
    }

    @Test
    void everyTeamStrategyNamesNodesOfItsTowersThatAWholeBuildOfEachCanOwnTogether() {
        for (StrategyTeams.Strategy strategy : StrategyTeams.all()) {
            for (TowerFactory.Type type : strategy.members()) {
                assertThat(TeamMeter.candidates(type, BUILDS.get(type), strategy.picks()))
                        .as(strategy.name() + " " + type).isNotEmpty();
            }
            for (String pick : strategy.picks()) {
                assertThat(strategy.members()).as(strategy.name() + " " + pick).anyMatch(type ->
                        TowerFixtures.tower(type, WorldFixtures.newWorld(), 0, 0).upgradeTree().node(pick).isPresent());
            }
        }
    }

    @Test
    void everyNamedStrategyIsMeasuredAsABuildOwningEachOfItsNodes() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            List<BenchBuilds.Build> builds = BUILDS.get(type);

            for (StrategyBuilds.Strategy strategy : StrategyBuilds.of(type)) {
                BenchBuilds.Build build = builds.stream()
                        .filter(each -> each.role().equals(BenchBuilds.STRATEGY) && each.label().endsWith(strategy.name()))
                        .findFirst().orElseThrow();
                assertThat(build.owned()).as(strategy.name()).containsAll(strategy.nodes());
            }
        }
    }

    @Test
    void aBuildNamedByItsNodesOwnsThemAndNoOtherMemberOfTheirClusters() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            BUILDS.get(type).stream().filter(build -> build.role().equals(BenchBuilds.FULL) && !build.owned().isEmpty()).forEach(whole -> {
                BenchBuilds.Build named = BenchBuilds.named(type, String.join("+", whole.owned()));

                assertThat(named.owned()).as(whole.label()).containsExactlyInAnyOrderElementsOf(whole.owned());
            });
        }
    }

    @Test
    void aNodeNamedAloneIsOwnedWithWhatItNeedsAtTheXpOfItsTier() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            UpgradeTree tree = BenchLane.treeOf(type);

            for (UpgradeNode node : tree.nodes()) {
                BenchBuilds.Build named = BenchBuilds.named(type, node.id());

                assertThat(named.owned()).as(node.id()).contains(node.id());
                assertThat(named.xp()).as(node.id()).isEqualTo(tree.tiers().get(node.tier()).xp());
            }
        }
    }

    @Test
    void aBuildNamingTwoMembersOfOneClusterIsRefused() {
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            for (UpgradeCluster cluster : BenchLane.treeOf(type).clusters()) {
                String both = String.join("+", cluster.memberIds().subList(0, 2));

                assertThatIllegalArgumentException().as(both).isThrownBy(() -> BenchBuilds.named(type, both));
            }
        }
    }
}
