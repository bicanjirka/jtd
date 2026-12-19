package td.balance;

import org.junit.jupiter.api.Test;
import td.tower.TowerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static td.balance.TowerSheetTest.build;
import static td.balance.TowerSheetTest.sheet;

/** How measured builds become tower prices and the verdicts of stages, roles, clusters, strategies and pairs. */
class TowerJudgeTest {

    /** A tower the sheet holds to be support: judged on what it adds, never a rival. */
    private static final String SUPPORT = Stream.of(TowerFactory.Type.values()).map(Enum::name)
            .filter(tower -> !TowerSheet.isRival(tower)).findFirst().orElseThrow();

    private static TowerJudge judge(List<List<String>> builds) {
        TowerSheet sheet = sheet(builds);
        return new TowerJudge(sheet, new NodePricer(sheet, Map.of(), Counters.of(List.of())));
    }

    @Test
    void aTowerNearItsBareWorthKeepsItsPriceAndOneFarFromItIsPricedAtItsWorth() {
        TowerJudge judge = judge(List.of(build("NEAR", BenchBuilds.BARE, BenchBuilds.BARE, 10, 3),
                build("CHEAP", BenchBuilds.BARE, BenchBuilds.BARE, 10, 2),
                build("DEAR", BenchBuilds.BARE, BenchBuilds.BARE, 10, 4)));

        TowerJudge.TowerPrice near = judge.price("NEAR");
        TowerJudge.TowerPrice cheap = judge.price("CHEAP");
        TowerJudge.TowerPrice dear = judge.price("DEAR");

        // The going rate is 0.3 Walkers a credit: worths of 10, 6.7 and 13.3, each as a multiple of five.
        assertThat(near.suggested()).isEqualTo(10);
        assertThat(near.verdict()).isEqualTo(ReportPage.OK);
        assertThat(cheap.suggested()).isEqualTo(5);
        assertThat(cheap.verdict()).isEqualTo("WARN price 10 -> 5");
        assertThat(dear.suggested()).isEqualTo(15);
    }

    @Test
    void aTowerWithinTheBandOfItsBareWorthKeepsItsPriceThoughItsWorthRoundsToAnother() {
        TowerJudge judge = judge(List.of(build("NEAR", BenchBuilds.BARE, BenchBuilds.BARE, 12, 2.8),
                build("OTHER", BenchBuilds.BARE, BenchBuilds.BARE, 10, 3)));

        TowerJudge.TowerPrice near = judge.price("NEAR");

        // The going rate is (2.8 / 12 + 3 / 10) / 2, so it is worth 10.5 credits: within a fifth of 12.
        assertThat(near.suggested()).isEqualTo(12);
        assertThat(near.verdict()).isEqualTo(ReportPage.OK);
    }

    @Test
    void aSupportTowerKeepsItsPriceAndIsNeitherJudgedNorPartOfTheGoingRate() {
        TowerJudge judge = judge(List.of(build(SUPPORT, BenchBuilds.BARE, BenchBuilds.BARE, 10, 30),
                build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, 2)));

        TowerJudge.TowerPrice support = judge.price(SUPPORT);
        TowerJudge.TowerPrice alone = judge.price("T");

        assertThat(support.suggested()).isEqualTo(10);
        assertThat(support.verdict()).isEqualTo(TowerJudge.NOT_JUDGED);
        assertThat(alone.verdict()).isEqualTo(ReportPage.OK);
    }

    @Test
    void aTowersOnlyStrategyHasNoSiblingToBeJudgedAgainst() {
        TowerJudge judge = judge(List.of(build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, 4),
                build("T", "strategy:alone", BenchBuilds.STRATEGY, 40, 12)));

        List<TowerJudge.StrategyStanding> standings = judge.strategies();

        assertThat(standings).singleElement().satisfies(standing -> assertThat(standing.verdict()).isEqualTo(ReportPage.OK));
    }

    @Test
    void aStrategyHoldingTheMostForACreditAloneLeadsAndOnePayingFarLessThanItIsWeak() {
        TowerJudge judge = judge(List.of(build("T", BenchBuilds.BARE, BenchBuilds.BARE, 10, 4),
                holdingAlone(build("T", "strategy:lead", BenchBuilds.STRATEGY, 10, 4), 8),
                holdingAlone(build("T", "strategy:dear", BenchBuilds.STRATEGY, 20, 4), 2)));

        List<TowerJudge.StrategyStanding> standings = judge.strategies();

        assertThat(standings.get(0).leads()).containsExactly("stream");
        assertThat(standings.get(0).verdict()).startsWith("DOMINANT go-to");
        assertThat(standings.get(1).leads()).isEmpty();
        assertThat(standings.get(1).verdict()).startsWith("WARN weak: pays x0.50");
    }

    /** {@code build} holding {@code walkers} of the sheet's scenario with no other tower on the lane. */
    private static List<String> holdingAlone(List<String> build, double walkers) {
        List<String> row = new ArrayList<>(build);
        row.set(9, String.valueOf(walkers));
        return row;
    }

    @Test
    void aStrategyLeadingMostOfAMixedWaveIsTheGoToWhateverItPays() {
        String verdict = TowerJudge.strategyVerdict(1, 1, 0.9);

        assertThat(verdict).startsWith("DOMINANT go-to");
    }

    @Test
    void aStrategyPayingWellUnderItsBestSiblingIsWeakAndOneNearItIsNot() {
        String weak = TowerJudge.strategyVerdict(1.5, 2, 0.2);
        String near = TowerJudge.strategyVerdict(1.8, 2, 0.2);

        assertThat(weak).startsWith("WARN weak");
        assertThat(near).isEqualTo(ReportPage.OK);
    }

    @Test
    void aStageThatIsTheBestBuyAgainstAllOfAWaveOrPaysFarAboveItsRivalsIsDominantAndOneFarBelowIsWeak() {
        String everywhere = TowerJudge.stageVerdict(1, 1);
        String strong = TowerJudge.stageVerdict(3, 0);
        String weak = TowerJudge.stageVerdict(0.3, 0);
        String level = TowerJudge.stageVerdict(1, 0);

        assertThat(everywhere).startsWith("DOMINANT the best buy against 100%");
        assertThat(strong).isEqualTo("DOMINANT pays x3.00 its rivals");
        assertThat(weak).isEqualTo("WARN weak: pays x0.30 its rivals");
        assertThat(level).isEqualTo(ReportPage.OK);
    }

    @Test
    void aTierFarDearerOrCheaperThanTheSameTierOfItsRivalsIsAWarning() {
        assertThat(TowerJudge.tierVerdict(1)).isEqualTo(ReportPage.OK);
        assertThat(TowerJudge.tierVerdict(5)).startsWith("WARN x5.00");
        assertThat(TowerJudge.tierVerdict(0.2)).startsWith("WARN x0.20");
    }

    @Test
    void aPairIsJudgedOnTheGeometricMeanOfWhatItHoldsTogetherOverApartWhereItHoldsAnything() {
        TowerJudge.Synergy strong = TowerJudge.synergy("A", "B", List.of("16", "1", "-", "0"));
        TowerJudge.Synergy clash = TowerJudge.synergy("A", "B", List.of("0.25", "1"));
        TowerJudge.Synergy level = TowerJudge.synergy("A", "B", List.of("1", "1"));

        assertThat(strong.mean()).isCloseTo(4, within(1e-9));
        assertThat(strong.verdict()).startsWith("WARN strong pair: x4.00");
        assertThat(clash.mean()).isCloseTo(0.5, within(1e-9));
        assertThat(clash.verdict()).startsWith("WARN clash: x0.50");
        assertThat(level.verdict()).isEqualTo(ReportPage.OK);
    }

    @Test
    void aPairWithASupportTowerIsNotJudged() {
        TowerJudge.Synergy synergy = TowerJudge.synergy(SUPPORT, "B", List.of("16", "1"));

        assertThat(synergy.verdict()).isEqualTo(TowerJudge.NOT_JUDGED);
    }

    @Test
    void aTeamTierThatMoreThanDoublesWhatACreditHoldsRunsAwayAndOneThatDoublesItDoesNot() {
        assertThat(TowerJudge.teamVerdict(TeamMeter.JUDGED, 2.5)).startsWith("WARN runaway: a credit holds x2.50");
        assertThat(TowerJudge.teamVerdict(TeamMeter.JUDGED, 2)).isEqualTo(ReportPage.OK);
        assertThat(TowerJudge.teamVerdict(TeamMeter.JUDGED, 0.9)).isEqualTo(ReportPage.OK);
    }

    @Test
    void aTierPayingFarAboveTheTierBelowIsCheapAndOneNearItIsNot() {
        assertThat(TowerJudge.climbVerdict("A", 1.5)).startsWith("WARN cheap tier: a credit buys x1.50");
        assertThat(TowerJudge.climbVerdict("A", 1.2)).isEqualTo(ReportPage.OK);
        assertThat(TowerJudge.climbVerdict("A", 0.7)).isEqualTo(ReportPage.OK);
        assertThat(TowerJudge.climbVerdict(SUPPORT, 1.5)).isEqualTo(TowerJudge.NOT_JUDGED);
    }

    @Test
    void aTowerTheTeamHoldsUnderHalfWithoutIsItsKeystone() {
        assertThat(TowerJudge.shareVerdict(0.4)).startsWith("WARN keystone: the team holds x0.40 without it");
        assertThat(TowerJudge.shareVerdict(0.5)).isEqualTo(ReportPage.OK);
        assertThat(TowerJudge.shareVerdict(0.9)).isEqualTo(ReportPage.OK);
    }

    @Test
    void aTeamWithSupportTowersIsNotJudged() {
        assertThat(TowerJudge.teamVerdict(TeamMeter.SUPPORTED, 2.5)).isEqualTo(TowerJudge.NOT_JUDGED);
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
        assertThat(TowerJudge.judged(TowerJudge.Relation.FLOOR, 10, Map.of("level", 10 * (1 - TowerSheet.NOISE / 2))))
                .isEqualTo(ReportPage.OK);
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
    void aMemberAheadEverywhereButWithinTheBandOfItsSiblingIsNotDominant() {
        TowerJudge.Pick ahead = new TowerJudge.Pick("ahead", 10, Map.of("stream", 10.0, "group", 10.0));
        TowerJudge.Pick near = new TowerJudge.Pick("near", 10 * (TowerJudge.PICK_BAND + 1) / 2, Map.of("stream", 9.0, "group", 9.0));

        List<String> verdicts = TowerJudge.pickVerdicts(List.of(ahead, near));

        assertThat(verdicts).containsExactly(ReportPage.OK, ReportPage.OK);
    }

    @Test
    void aMemberFarAheadInAllAndBehindOnlyWithinTheBenchsNoiseIsDominant() {
        TowerJudge.Pick strong = new TowerJudge.Pick("strong", 10, Map.of("stream", 10.0, "group", 10.0));
        TowerJudge.Pick weak = new TowerJudge.Pick("weak", 5, Map.of("stream", 10 * (1 + TowerSheet.NOISE / 2), "group", 2.0));

        List<String> verdicts = TowerJudge.pickVerdicts(List.of(strong, weak));

        assertThat(verdicts.get(0)).startsWith("DOMINANT");
    }

    @Test
    void aMemberFarAheadInAllButBehindSomewhereIsNotDominant() {
        TowerJudge.Pick strong = new TowerJudge.Pick("strong", 10, Map.of("stream", 18.0, "group", 2.0));
        TowerJudge.Pick weak = new TowerJudge.Pick("weak", 5, Map.of("stream", 4.0, "group", 6.0));

        List<String> verdicts = TowerJudge.pickVerdicts(List.of(strong, weak));

        assertThat(verdicts.get(0)).isEqualTo(ReportPage.OK);
    }
}
