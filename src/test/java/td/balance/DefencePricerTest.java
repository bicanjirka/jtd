package td.balance;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import td.balance.DefencePricer.Ground;
import td.balance.DefencePricer.Yardstick;
import td.balance.RoundMeter.LanePower;
import td.path.Point;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class DefencePricerTest {

    private static final Offset<Double> EXACT = Offset.offset(1e-9);
    private static final double GROWTH = 2;
    private static final Yardstick TWO_STEPS = new Yardstick(
            List.of(new Yardstick.Step(10, 4), new Yardstick.Step(40, 10)), 2, GROWTH);

    @Test
    void theYardstickIsTheAverageMemberOfTheJudgedTeamAtEachStage() {
        TeamSheet teams = TeamSheet.of(List.of(
                List.of("team", "stage", "members", "cost", "stream", "stream apart", "stream synergy", "builds"),
                List.of(TeamMeter.JUDGED, "-1", "A B", "30", "10", "8", "1.25", ""),
                List.of(TeamMeter.JUDGED, "0", "A B", "80", "40", "20", "2", ""),
                List.of("other", "-1", "A", "10", "90", "90", "1", "")));

        Yardstick yardstick = Yardstick.of(teams);

        assertThat(yardstick.types()).isEqualTo(2);
        assertThat(yardstick.steps()).containsExactly(new Yardstick.Step(15, 5), new Yardstick.Step(40, 20));
    }

    @Test
    void theCheapestDefenceBuildsBareTowersBeforeItUpgradesOne() {
        Ground ground = ground(new double[] {1}, new double[] {1});

        double cost = ground.cost(List.of(new LanePower("", 8, 0)));

        assertThat(cost).isEqualTo(20, EXACT);
    }

    @Test
    void aTierIsBoughtOnlyOnceAWholeTeamStandsHoweverCheapItIs() {
        Yardstick cheapTier = new Yardstick(List.of(new Yardstick.Step(10, 4), new Yardstick.Step(15, 20)), 2, GROWTH);
        Ground ground = new Ground(cheapTier, List.of(new Point(0, 0), new Point(1, 0)),
                List.of(new double[] {1}, new double[] {1}));

        double cost = ground.cost(List.of(new LanePower("", 8, 0)));

        assertThat(cost).isEqualTo(10 + 10, EXACT);
    }

    @Test
    void aTowerBoughtOnceEveryKindStandsPaysForBeingACopy() {
        Ground ground = ground(new double[] {1}, new double[] {1}, new double[] {1});

        double cost = ground.cost(List.of(new LanePower("", 12, 0)));

        assertThat(cost).isEqualTo(10 + 10 + 10 * GROWTH, EXACT);
    }

    @Test
    void aTowerThatReachesTwiceTheLaneHoldsTwiceAsMuch() {
        Ground ground = ground(new double[] {2}, new double[] {1});

        double cost = ground.cost(List.of(new LanePower("", 8, 0)));

        assertThat(cost).isEqualTo(10, EXACT);
    }

    @Test
    void aBoardWithNoRoomLeftPricesTheRestAsItsLastTower() {
        Ground ground = ground(new double[] {1});

        double cost = ground.cost(List.of(new LanePower("", 16, 0)));

        assertThat(cost).isEqualTo(40 + 6 * (30.0 / 6), EXACT);
    }

    @Test
    void aTowerServesOneLaneOnly() {
        Ground ground = ground(new double[] {1, 1}, new double[] {1, 1});
        LanePower lane = new LanePower("", 4, 0);

        assertThat(ground.cost(List.of(lane, lane))).isEqualTo(20, EXACT);
    }

    private static Ground ground(double[]... reach) {
        List<Point> cells = IntStream.range(0, reach.length).mapToObj(x -> new Point(x, 0)).toList();
        return new Ground(TWO_STEPS, cells, List.of(reach));
    }
}
