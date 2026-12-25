package td.balance;

import org.junit.jupiter.api.Test;
import td.tower.TowerFactory;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** How the bench searches the lane for what a build holds, and how a wave spreads the health searched. */
class CapacityMeterTest {

    private static final BenchScenarios.Scenario STREAM = BenchScenarios.all().stream()
            .filter(scenario -> scenario.name().equals("stream")).findFirst().orElseThrow();

    @Test
    void theHealthABuildHoldsLiesBetweenOneItHoldsAndOneThatLeaks() {
        CapacityMeter meter = new CapacityMeter(new CapacitySearch(1, 0.1), List.of(STREAM), WalkerWeights.plain(),
                BenchLane.HouseCaster.OFF);
        List<BenchLane.Stand> stands = List.of(new BenchLane.Stand(TowerFactory.Type.SNIPER, BenchLane.SUBJECT, List.of()));

        double held = meter.threshold(STREAM, stands, 60);

        assertThat(held).isPositive();
        assertThat(BenchLane.holds(STREAM, stands, held / 2, 1L, BenchLane.HouseCaster.OFF)).isTrue();
        assertThat(BenchLane.holds(STREAM, stands, held * 2, 1L, BenchLane.HouseCaster.OFF)).isFalse();
    }

    @Test
    void theSearchFindsTheSameHealthFromAGuessFarBelowAndFarAbove() {
        CapacityMeter meter = new CapacityMeter(new CapacitySearch(1, 0.05), List.of(STREAM), WalkerWeights.plain(),
                BenchLane.HouseCaster.OFF);
        List<BenchLane.Stand> stands = List.of(new BenchLane.Stand(TowerFactory.Type.SNIPER, BenchLane.SUBJECT, List.of()));

        double fromBelow = meter.threshold(STREAM, stands, 1);
        double fromAbove = meter.threshold(STREAM, stands, 5_000);

        assertThat(fromBelow / fromAbove).isBetween(0.8, 1.25);
    }

    @Test
    void aTowerThatLandsNothingHoldsNothing() {
        CapacityMeter meter = new CapacityMeter(new CapacitySearch(1, 0.1), List.of(STREAM), WalkerWeights.plain(),
                BenchLane.HouseCaster.OFF);

        double held = meter.threshold(STREAM,
                List.of(new BenchLane.Stand(TowerFactory.Type.BEACON, BenchLane.SUBJECT, List.of())), 60);

        assertThat(held).isZero();
    }

    @Test
    void aWavesEnemiesDifferInHealthAroundTheHealthSearched() {
        double total = 0;
        for (int slot = 0; slot < STREAM.count(); slot++) {
            total += STREAM.share(slot);
        }

        assertThat(total).isCloseTo(STREAM.count(), within(1e-9));
        assertThat(STREAM.share(0)).isNotEqualTo(STREAM.share(1));
    }
}
