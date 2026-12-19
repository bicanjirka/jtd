package td.balance;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** The capacity search on predicates written in the test. */
class CapacitySearchTest {

    private static final double TOLERANCE = 0.02;

    @Test
    void aDefenceThatNoHealthGetsPastHoldsWithoutBound() {
        CapacitySearch search = new CapacitySearch(1, TOLERANCE);

        double held = search.over(_ -> _ -> true, 60);

        assertThat(held).isInfinite();
    }

    @Test
    void theEdgeIsAveragedOverTheSeedsEachWithItsOwnWayOfPlaying() {
        CapacitySearch search = new CapacitySearch(2, TOLERANCE);
        double first = 1_000;
        double second = 3_000;

        double held = search.over(seed -> health -> health <= (seed == CapacitySearch.FIRST_SEED ? first : second), 60);

        double spread = Math.sqrt(1 + TOLERANCE);
        assertThat(held).isBetween((first + second) / 2 / spread, (first + second) / 2 * spread);
    }
}
