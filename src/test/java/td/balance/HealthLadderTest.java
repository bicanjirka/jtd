package td.balance;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** The ladder of healths on predicates written in the test. */
class HealthLadderTest {

    private static final HealthLadder LADDER = new HealthLadder(1, 12);

    private static double meanOf(List<Double> held) {
        return Math.exp(held.stream().mapToDouble(Math::log).average().orElseThrow());
    }

    @Test
    void whereOneHealthPartsWhatHoldsFromWhatLeaksItFindsThatHealthFromAnyGuess() {
        double near = meanOf(LADDER.held(_ -> health -> health <= 1_000, 900));
        double far = meanOf(LADDER.held(_ -> health -> health <= 1_000, 60));

        assertThat(near).isCloseTo(1_000, within(20.0));
        assertThat(far).isCloseTo(1_000, within(20.0));
    }

    @Test
    void aGapBelowTheHighestHealthHeldCostsItsWidthFromAnyGuess() {
        double near = meanOf(LADDER.held(_ -> health -> health <= 1_000 && !(health > 400 && health <= 500), 900));
        double inTheGap = meanOf(LADDER.held(_ -> health -> health <= 1_000 && !(health > 400 && health <= 500), 450));

        assertThat(near).isCloseTo(800, within(20.0));
        assertThat(inTheGap).isCloseTo(800, within(20.0));
    }

    @Test
    void aDefenceThatHoldsNothingHoldsZeroAndOneNothingGetsPastHoldsWithoutBound() {
        assertThat(LADDER.held(_ -> _ -> false, 700)).containsOnly(0.0);
        assertThat(LADDER.held(_ -> _ -> true, 700)).containsOnly(Double.POSITIVE_INFINITY);
    }
}
