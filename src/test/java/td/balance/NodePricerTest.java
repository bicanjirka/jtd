package td.balance;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.balance.TowerSheetTest.build;
import static td.balance.TowerSheetTest.sheet;
import static td.balance.TowerSheetTest.weighing;

/** How measured builds become node worths and prices. */
class NodePricerTest {

    private static NodePricer pricer(List<List<String>> builds) {
        return new NodePricer(sheet(builds), Map.of(), Counters.of(List.of()));
    }

    private static double worthOf(NodePricer pricer, int line) {
        return pricer.worth("T", pricer.lines("T").get(line)).worth();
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
    void aPriceWithinAQuarterOfTheSuggestionIsRight() {
        int suggested = 40;

        String verdict = NodePricer.priceVerdict((int) (suggested * (1 + NodePricer.PRICE_BAND)), suggested);

        assertThat(verdict).isEqualTo(ReportPage.OK);
    }

    @Test
    void aNodeTheBenchDoesNotShowKeepsWhatItCostsOverTheBuildItIsWeighedAgainst() {
        int bareCost = 10;
        int lineCost = 17;
        NodePricer pricer = pricer(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, bareCost, 2),
                weighing(build("T", "line:quiet", BenchBuilds.LINE, lineCost, 2, "quiet"), "quiet", BenchBuilds.BARE)));

        NodePricer.NodePrice price = pricer.price("T", pricer.lines("T").getFirst());

        assertThat(price.now()).isEqualTo(lineCost - bareCost);
        assertThat(price.suggested()).isEqualTo(lineCost - bareCost);
    }

    @Test
    void aNodeWeighedOnlyAgainstTheBuildBeforeItIsWorthWhatItAddsThere() {
        double bare = 2;
        double with = 5;
        NodePricer pricer = pricer(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:a", BenchBuilds.LINE, 15, with, "a"), "a", BenchBuilds.BARE)));

        double worth = worthOf(pricer, 0);

        assertThat(worth).isCloseTo((with - bare) / (bare / 10), within(1e-9));
    }

    @Test
    void aNodeCarryingMostOfItsWholeTreesPowerIsDominant() {
        double bare = 2;
        NodePricer pricer = pricer(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:a", BenchBuilds.LINE, 15, bare * 4, "a"), "a", BenchBuilds.BARE),
                build("T", "full:0", BenchBuilds.FULL, 15, bare * 4, "a"),
                weighing(build("T", "without-top:a", BenchBuilds.WITHOUT_AT_TOP, 10, bare), "a", "full:0")));

        String verdict = pricer.price("T", pricer.lines("T").getFirst()).verdict();

        assertThat(verdict).startsWith("DOMINANT node");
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
    void theWorthsOfATiersNodesAddUpToWhatTheTierAddsThoughTheNodesMultiplyEachOther() {
        double bare = 2;
        double a = 2;
        double b = 1.5;
        NodePricer pricer = pricer(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:a", BenchBuilds.LINE, 15, bare * a, "a"), "a", BenchBuilds.BARE),
                weighing(build("T", "line:b", BenchBuilds.LINE, 15, bare * b, "b"), "b", BenchBuilds.BARE),
                build("T", "full:0", BenchBuilds.FULL, 20, bare * a * b, "a", "b"),
                weighing(build("T", "without:a", BenchBuilds.WITHOUT, 15, bare * b, "b"), "a", "full:0"),
                weighing(build("T", "without:b", BenchBuilds.WITHOUT, 15, bare * a, "a"), "b", "full:0")));

        double worthOfA = worthOf(pricer, 0);
        double worthOfB = worthOf(pricer, 1);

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
        NodePricer pricer = pricer(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:early", BenchBuilds.LINE, 15, bare * each, "early"), "early", BenchBuilds.BARE),
                weighing(build("T", "line:late", BenchBuilds.LINE, 15, bare * each, "late"), "late", BenchBuilds.BARE, 1),
                build("T", "full:0", BenchBuilds.FULL, 15, bare * each, "early"),
                build("T", "full:1", BenchBuilds.FULL, 20, bare * each * each, "early", "late"),
                weighing(build("T", "without:early", BenchBuilds.WITHOUT, 10, bare), "early", "full:0"),
                weighing(build("T", "without:late", BenchBuilds.WITHOUT, 15, bare * each, "early"), "late", "full:1", 1),
                weighing(build("T", "without-top:early", BenchBuilds.WITHOUT_AT_TOP, 15, bare * each, "late"), "early", "full:1"),
                weighing(build("T", "without-top:late", BenchBuilds.WITHOUT_AT_TOP, 15, bare * each, "early"), "late", "full:1", 1)));

        double early = worthOf(pricer, 0);
        double late = worthOf(pricer, 1);

        double rate = bare / 10;
        double whenBought = (bare * each - bare) / rate;
        assertThat(early).isGreaterThan(whenBought);
        assertThat(early).isLessThan(late);
        assertThat(early + late).isCloseTo((bare * each * each - bare) / rate, within(0.02));
    }

    @Test
    void theMembersOfAClusterShareTheDearestMembersPrice() {
        double bare = 2;
        TowerSheet sheet = sheet(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:strong", BenchBuilds.LINE, 15, bare * 4, "strong"), "strong", BenchBuilds.BARE),
                weighing(build("T", "line:weak", BenchBuilds.LINE, 15, bare * 2, "weak"), "weak", BenchBuilds.BARE),
                build("T", "full:0", BenchBuilds.FULL, 15, bare * 4, "strong"),
                weighing(build("T", "full:0:weak", BenchBuilds.FULL, 15, bare * 2, "weak"), "weak", ""),
                weighing(build("T", "without:strong", BenchBuilds.WITHOUT, 10, bare), "strong", "full:0"),
                weighing(build("T", "without:weak", BenchBuilds.WITHOUT, 10, bare), "weak", "full:0:weak"),
                weighing(build("T", "line:solo", BenchBuilds.LINE, 15, bare * 2, "solo"), "solo", BenchBuilds.BARE)));
        NodePricer clustered = new NodePricer(sheet,
                Map.of("T", List.of(new NodePricer.Cluster("pick one", List.of("strong", "weak"), false))), Counters.of(List.of()));
        NodePricer apart = new NodePricer(sheet, Map.of(), Counters.of(List.of()));
        List<TowerSheet.Held> lines = clustered.lines("T");

        int strong = clustered.price("T", lines.get(0)).suggested();
        int weak = clustered.price("T", lines.get(1)).suggested();
        int solo = clustered.price("T", lines.get(2)).suggested();

        assertThat(weak).isEqualTo(strong);
        assertThat(weak).isGreaterThan(apart.price("T", lines.get(1)).suggested());
        assertThat(solo).isEqualTo(apart.price("T", lines.get(2)).suggested()).isLessThan(strong);
    }

    @Test
    void aClusterMemberTheBenchDoesNotShowDoesNotSetTheClustersPrice() {
        double bare = 2;
        TowerSheet sheet = sheet(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:shown", BenchBuilds.LINE, 15, bare * 2, "shown"), "shown", BenchBuilds.BARE),
                weighing(build("T", "line:quiet", BenchBuilds.LINE, 60, bare, "quiet"), "quiet", BenchBuilds.BARE)));
        NodePricer clustered = new NodePricer(sheet,
                Map.of("T", List.of(new NodePricer.Cluster("pick one", List.of("shown", "quiet"), false))), Counters.of(List.of()));
        NodePricer apart = new NodePricer(sheet, Map.of(), Counters.of(List.of()));
        List<TowerSheet.Held> lines = clustered.lines("T");

        int quiet = clustered.price("T", lines.get(1)).suggested();

        assertThat(quiet).isEqualTo(apart.price("T", lines.get(0)).suggested())
                .isLessThan(apart.price("T", lines.get(1)).suggested());
    }

    @Test
    void aNodeOthersNeedIsNotCreditedWithWhatTheyAdd() {
        double bare = 2;
        double behind = 2;
        NodePricer pricer = pricer(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:gate", BenchBuilds.LINE, 15, bare, "gate"), "gate", BenchBuilds.BARE),
                weighing(build("T", "before:behind", BenchBuilds.BEFORE, 15, bare, "gate"), "behind", ""),
                weighing(build("T", "line:behind", BenchBuilds.LINE, 20, bare * behind, "gate", "behind"), "behind", "before:behind"),
                build("T", "full:0", BenchBuilds.FULL, 20, bare * behind, "gate", "behind"),
                weighing(build("T", "without:gate", BenchBuilds.WITHOUT, 10, bare), "gate", "full:0"),
                weighing(build("T", "without:behind", BenchBuilds.WITHOUT, 15, bare, "gate"), "behind", "full:0")));

        String gate = pricer.price("T", pricer.lines("T").get(0)).verdict();
        double needsIt = worthOf(pricer, 1);

        assertThat(gate).startsWith("UNMEASURED");
        assertThat(needsIt).isCloseTo((bare * behind - bare) / (bare / 10), within(0.02));
    }

    @Test
    void aNodeEveryBuildHoldsLessWithIsABreach() {
        double bare = 4;
        NodePricer pricer = pricer(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:trap", BenchBuilds.LINE, 15, bare / 2, "trap"), "trap", BenchBuilds.BARE),
                build("T", "full:0", BenchBuilds.FULL, 15, bare / 2, "trap"),
                weighing(build("T", "without:trap", BenchBuilds.WITHOUT, 10, bare), "trap", "full:0")));

        String verdict = pricer.price("T", pricer.lines("T").getFirst()).verdict();

        assertThat(verdict).startsWith("BREACH");
    }

    @Test
    void aMixedWaveMayRaiseACountersPriceAndNeverLowersIt() {
        double bare = 2;
        Counters counters = Counters.of(Stream.of("dear", "cheap").flatMap(node -> Stream.of(
                List.of("T", node, "whole", BenchEnemy.PLAIN.id(), "3600", "10", "0", "10", "0", "1"),
                List.of("T", node, "whole", BenchEnemy.MENDING.id(), "3600", "10", "0", "13", "0", "1.3"))).toList());
        NodePricer pricer = new NodePricer(sheet(List.of(
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, bare),
                weighing(build("T", "line:dear", BenchBuilds.LINE, 70, bare * 3, "dear"), "dear", BenchBuilds.BARE),
                weighing(build("T", "line:cheap", BenchBuilds.LINE, 15, bare * 3, "cheap"), "cheap", BenchBuilds.BARE))),
                Map.of(), counters);

        NodePricer.NodePrice dear = pricer.price("T", pricer.lines("T").get(0));
        NodePricer.NodePrice cheap = pricer.price("T", pricer.lines("T").get(1));

        assertThat(dear.suggested()).isEqualTo(dear.now());
        assertThat(dear.verdict()).startsWith("COUNTER");
        assertThat(cheap.suggested()).isGreaterThan(cheap.now());
        assertThat(cheap.verdict()).startsWith("WARN price");
    }
}
