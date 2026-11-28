package td.balance;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.balance.TowerSheetTest.build;
import static td.balance.TowerSheetTest.sheet;
import static td.balance.TowerSheetTest.weighing;

/** How measured builds become node worths, prices and verdicts. */
class TowerReportTest {

    private static final int WORTH = 8;
    private static final int SUGGESTED = 10;
    private static final int VERDICT = 13;
    private static final List<List<String>> NO_PAIRS = List.of(List.of("tower", "build", "with", "withBuild", "cost"));

    private static List<List<String>> nodes(List<List<String>> builds) {
        return new TowerReport(sheet(builds), Map.of(), NO_PAIRS).nodes().rows();
    }

    @Test
    void aNodeIsPricedAtItsWorthAsAMultipleOfFiveWhateverItsTier() {
        double worth = 41;
        int fair = 40;

        NodePricer.Price right = NodePricer.priced(NodePricer.Reading.MEASURED, worth, fair);
        NodePricer.Price off = NodePricer.priced(NodePricer.Reading.MEASURED, worth, fair * 2);

        assertThat(right.suggested()).isEqualTo(fair);
        assertThat(right.verdict()).isEqualTo(ReportPage.OK);
        assertThat(off.verdict()).startsWith("WARN price").endsWith("-> " + fair);
    }

    @Test
    void aNodeWorthNextToNothingStillCostsFive() {
        NodePricer.Price price = NodePricer.priced(NodePricer.Reading.MEASURED, 0.01, 1);

        assertThat(price.suggested()).isEqualTo(5);
    }

    @Test
    void aSmallPriceOffByLessThanTheBenchMovesItIsRight() {
        int suggested = 5;

        assertThat(NodePricer.priceVerdict(suggested + NodePricer.SMALL_CHANGE, suggested)).isEqualTo(ReportPage.OK);
        assertThat(NodePricer.priceVerdict(suggested + NodePricer.SMALL_CHANGE + 1, suggested)).startsWith("WARN price");
    }

    @Test
    void aNodeTheBenchDoesNotShowKeepsItsPriceAndOneThatLowersItsBuildsIsABreach() {
        int kept = 7;

        NodePricer.Price quiet = NodePricer.priced(NodePricer.Reading.QUIET, 0, kept);
        NodePricer.Price lowers = NodePricer.priced(NodePricer.Reading.LOWERS, -5, kept);

        assertThat(quiet.verdict()).startsWith("UNMEASURED");
        assertThat(quiet.suggested()).isEqualTo(kept);
        assertThat(lowers.verdict()).startsWith("BREACH");
    }

    @Test
    void aStrategyLeadingMostOfAMixedWaveIsTheGoToWhateverItPays() {
        String verdict = TowerJudge.strategyVerdict(1, 1, 0.9);

        assertThat(verdict).startsWith("DOMINANT go-to");
    }

    @Test
    void aStrategyPayingWellUnderItsBestSiblingIsWeakAndOneNearItIsNot() {
        String weak = TowerJudge.strategyVerdict(0.5, 1, 0.2);
        String near = TowerJudge.strategyVerdict(0.9, 1, 0.2);

        assertThat(weak).startsWith("WARN weak");
        assertThat(near).isEqualTo(ReportPage.OK);
    }

    @Test
    void aTowersOnlyStrategyHasNoSiblingToBeJudgedAgainst() {
        List<List<String>> rows = new TowerReport(sheet(List.of(build("T", TowerBench.BARE, TowerBench.BARE, 10, 4),
                build("T", "strategy:alone", TowerBench.STRATEGY, 40, 12))), Map.of(), NO_PAIRS).strategies().rows();

        assertThat(rows).singleElement().satisfies(row -> assertThat(row.getLast()).isEqualTo(ReportPage.OK));
    }

    @Test
    void aCeilingIsBrokenOnlyByARivalClearlyAboveIt() {
        Map<String, Double> rivals = new LinkedHashMap<>();
        rivals.put("level", 10 * (1 + TowerSheet.NOISE / 2));
        rivals.put("above", 15.0);

        String verdict = TowerJudge.judged(TowerJudge.Relation.CEILING, 10, rivals);

        assertThat(verdict).startsWith("BREACH").contains("above x1.50").doesNotContain("level");
        assertThat(TowerJudge.judged(TowerJudge.Relation.CEILING, 10, Map.of("level", 10.0))).isEqualTo(ReportPage.OK);
    }

    @Test
    void aFloorIsBrokenOnlyByARivalClearlyBelowIt() {
        String verdict = TowerJudge.judged(TowerJudge.Relation.FLOOR, 10, Map.of("below", 5.0));

        assertThat(verdict).startsWith("BREACH").contains("below x0.50");
        assertThat(TowerJudge.judged(TowerJudge.Relation.FLOOR, 10, Map.of("above", 30.0))).isEqualTo(ReportPage.OK);
    }

    @Test
    void twoTowersMeantToBeLevelBreakTheRuleFarApartEitherWay() {
        double near = 10 * (TowerJudge.NEAR + 1) / 2;

        assertThat(TowerJudge.judged(TowerJudge.Relation.EQUAL, 10, Map.of("near", near))).isEqualTo(ReportPage.OK);
        assertThat(TowerJudge.judged(TowerJudge.Relation.EQUAL, 10, Map.of("weak", 10 * TowerJudge.NEAR / 2))).startsWith("BREACH");
        assertThat(TowerJudge.judged(TowerJudge.Relation.EQUAL, 10, Map.of("strong", 20 / TowerJudge.NEAR))).startsWith("BREACH");
    }

    @Test
    void aClusterMemberAheadOfTheOthersEverywhereIsDominantAndTheOthersAreWeakerPicks() {
        TowerJudge.Pick strong = new TowerJudge.Pick("strong", 10, Map.of("stream", 10.0, "group", 10.0));
        TowerJudge.Pick weak = new TowerJudge.Pick("weak", 5, Map.of("stream", 5.0, "group", 5.0));

        List<String> verdicts = TowerJudge.pickVerdicts(List.of(strong, weak));

        assertThat(verdicts.get(0)).startsWith("DOMINANT");
        assertThat(verdicts.get(1)).startsWith("WARN weaker pick");
        assertThat(strong.aheadAt(List.of(strong, weak))).containsExactlyInAnyOrder("stream", "group");
    }

    @Test
    void clusterMembersEachAheadSomewhereAndNearInAllAreBalanced() {
        TowerJudge.Pick one = new TowerJudge.Pick("one", 10, Map.of("stream", 14.0, "group", 6.0));
        TowerJudge.Pick other = new TowerJudge.Pick("other", 10 * (TowerJudge.PICK_BAND + 1) / 2, Map.of("stream", 5.0, "group", 13.0));

        List<String> verdicts = TowerJudge.pickVerdicts(List.of(one, other));

        assertThat(verdicts).containsExactly(ReportPage.OK, ReportPage.OK);
        assertThat(one.aheadAt(List.of(one, other))).containsExactly("stream");
        assertThat(other.aheadAt(List.of(one, other))).containsExactly("group");
    }

    @Test
    void aMemberFarAheadInAllButBehindSomewhereIsNotDominant() {
        TowerJudge.Pick strong = new TowerJudge.Pick("strong", 10, Map.of("stream", 18.0, "group", 2.0));
        TowerJudge.Pick weak = new TowerJudge.Pick("weak", 5, Map.of("stream", 4.0, "group", 6.0));

        List<String> verdicts = TowerJudge.pickVerdicts(List.of(strong, weak));

        assertThat(verdicts.get(0)).isEqualTo(ReportPage.OK);
    }

    @Test
    void theWorthsOfATiersNodesAddUpToWhatTheTierAddsThoughTheNodesMultiplyEachOther() {
        double bare = 2;
        double a = 2;
        double b = 1.5;
        List<List<String>> rows = nodes(List.of(
                build("T", TowerBench.BARE, TowerBench.BARE, 10, bare),
                weighing(build("T", "line:a", TowerBench.LINE, 15, bare * a, "a"), "a", TowerBench.BARE),
                weighing(build("T", "line:b", TowerBench.LINE, 15, bare * b, "b"), "b", TowerBench.BARE),
                build("T", "full:0", TowerBench.FULL, 20, bare * a * b, "a", "b"),
                weighing(build("T", "without:a", TowerBench.WITHOUT, 15, bare * b, "b"), "a", "full:0"),
                weighing(build("T", "without:b", TowerBench.WITHOUT, 15, bare * a, "a"), "b", "full:0")));

        double worthOfA = Double.parseDouble(rows.get(0).get(WORTH));
        double worthOfB = Double.parseDouble(rows.get(1).get(WORTH));

        double rate = bare / 10;
        double lostWithoutA = bare * a * b - bare * b;
        double lostWithoutB = bare * a * b - bare * a;
        assertThat(worthOfA + worthOfB).isCloseTo((bare * a * b - bare) / rate, within(0.02));
        assertThat(worthOfA / worthOfB).isCloseTo(lostWithoutA / lostWithoutB, within(0.02));
    }

    @Test
    void anEarlyNodeIsCreditedWithPartOfWhatItMultipliesLater() {
        double bare = 2;
        double each = 2;
        List<List<String>> rows = nodes(List.of(
                build("T", TowerBench.BARE, TowerBench.BARE, 10, bare),
                weighing(build("T", "line:early", TowerBench.LINE, 15, bare * each, "early"), "early", TowerBench.BARE),
                weighing(build("T", "line:late", TowerBench.LINE, 15, bare * each, "late"), "late", TowerBench.BARE, 1),
                build("T", "full:0", TowerBench.FULL, 15, bare * each, "early"),
                build("T", "full:1", TowerBench.FULL, 20, bare * each * each, "early", "late"),
                weighing(build("T", "without:early", TowerBench.WITHOUT, 10, bare), "early", "full:0"),
                weighing(build("T", "without:late", TowerBench.WITHOUT, 15, bare * each, "early"), "late", "full:1", 1),
                weighing(build("T", "without-top:early", TowerBench.WITHOUT_AT_TOP, 15, bare * each, "late"), "early", "full:1"),
                weighing(build("T", "without-top:late", TowerBench.WITHOUT_AT_TOP, 15, bare * each, "early"), "late", "full:1", 1)));

        double early = Double.parseDouble(rows.get(0).get(WORTH));
        double late = Double.parseDouble(rows.get(1).get(WORTH));

        double rate = bare / 10;
        double whenBought = (bare * each - bare) / rate;
        assertThat(early).isGreaterThan(whenBought);
        assertThat(early).isLessThan(late);
        assertThat(early + late).isCloseTo((bare * each * each - bare) / rate, within(0.02));
    }

    @Test
    void theMembersOfAClusterShareTheDearestMembersPrice() {
        double bare = 2;
        List<List<String>> builds = List.of(
                build("T", TowerBench.BARE, TowerBench.BARE, 10, bare),
                weighing(build("T", "line:strong", TowerBench.LINE, 15, bare * 4, "strong"), "strong", TowerBench.BARE),
                weighing(build("T", "line:weak", TowerBench.LINE, 15, bare * 2, "weak"), "weak", TowerBench.BARE),
                build("T", "full:0", TowerBench.FULL, 15, bare * 4, "strong"),
                weighing(build("T", "full:0:weak", TowerBench.FULL, 15, bare * 2, "weak"), "weak", ""),
                weighing(build("T", "without:strong", TowerBench.WITHOUT, 10, bare), "strong", "full:0"),
                weighing(build("T", "without:weak", TowerBench.WITHOUT, 10, bare), "weak", "full:0:weak"));
        TowerReport report = new TowerReport(sheet(builds),
                Map.of("T", List.of(new NodePricer.Cluster("pick one", List.of("strong", "weak"), false))), NO_PAIRS);

        List<List<String>> rows = report.nodes().rows();

        int alone = Integer.parseInt(new TowerReport(sheet(builds), Map.of(), NO_PAIRS).nodes().rows().get(1).get(SUGGESTED));
        assertThat(rows.get(1).get(SUGGESTED)).isEqualTo(rows.get(0).get(SUGGESTED));
        assertThat(Integer.parseInt(rows.get(1).get(SUGGESTED))).isGreaterThan(alone);
    }

    @Test
    void aNodeOthersNeedIsNotCreditedWithWhatTheyAdd() {
        double bare = 2;
        double behind = 2;
        List<List<String>> rows = nodes(List.of(
                build("T", TowerBench.BARE, TowerBench.BARE, 10, bare),
                weighing(build("T", "line:gate", TowerBench.LINE, 15, bare, "gate"), "gate", TowerBench.BARE),
                weighing(build("T", "before:behind", TowerBench.BEFORE, 15, bare, "gate"), "behind", ""),
                weighing(build("T", "line:behind", TowerBench.LINE, 20, bare * behind, "gate", "behind"), "behind", "before:behind"),
                build("T", "full:0", TowerBench.FULL, 20, bare * behind, "gate", "behind"),
                weighing(build("T", "without:gate", TowerBench.WITHOUT, 10, bare), "gate", "full:0"),
                weighing(build("T", "without:behind", TowerBench.WITHOUT, 15, bare, "gate"), "behind", "full:0")));

        List<String> gate = rows.get(0);
        List<String> needsIt = rows.get(1);

        assertThat(gate.get(VERDICT)).startsWith("UNMEASURED");
        assertThat(Double.parseDouble(needsIt.get(WORTH))).isCloseTo((bare * behind - bare) / (bare / 10), within(0.02));
    }

    @Test
    void aNodeEveryBuildHoldsLessWithIsABreach() {
        double bare = 4;
        List<List<String>> rows = nodes(List.of(
                build("T", TowerBench.BARE, TowerBench.BARE, 10, bare),
                weighing(build("T", "line:trap", TowerBench.LINE, 15, bare / 2, "trap"), "trap", TowerBench.BARE),
                build("T", "full:0", TowerBench.FULL, 15, bare / 2, "trap"),
                weighing(build("T", "without:trap", TowerBench.WITHOUT, 10, bare), "trap", "full:0")));

        assertThat(rows.getFirst().get(VERDICT)).startsWith("BREACH");
    }
}
