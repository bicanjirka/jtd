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
    void theYardstickIsTheAverageOfTheTowersAtEachStage() {
        TowerSheet sheet = TowerSheetTest.sheet(List.of(
                TowerSheetTest.build("A", BenchBuilds.BARE, BenchBuilds.BARE, 10, 4),
                TowerSheetTest.build("A", "full:0", BenchBuilds.FULL, 30, 8, "a"),
                TowerSheetTest.build("B", BenchBuilds.BARE, BenchBuilds.BARE, 20, 6),
                TowerSheetTest.build("B", "full:0", BenchBuilds.FULL, 50, 12, "b")));

        Yardstick yardstick = Yardstick.of(sheet);

        assertThat(yardstick.types()).isEqualTo(2);
        assertThat(yardstick.steps()).containsExactly(new Yardstick.Step(15, 5), new Yardstick.Step(40, 10));
    }

    @Test
    void theCheapestDefenceBuildsBareTowersBeforeItUpgradesOne() {
        Ground ground = ground(new double[] {1}, new double[] {1});

        double cost = ground.cost(List.of(new LanePower("", 8, 0)));

        assertThat(cost).isEqualTo(20, EXACT);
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
