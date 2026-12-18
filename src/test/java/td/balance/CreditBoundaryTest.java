package td.balance;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/** The least purse a defence wins with, found from its verdicts alone. */
class CreditBoundaryTest {

    private static final int FROM = 1600;

    @ParameterizedTest(name = "winning from {0}")
    @ValueSource(ints = {137, 1600, 3001})
    void theBoundaryWinsAndLiesWithinATwentiethAboveTheLeastPurseThatWins(int wins) {
        int boundary = CreditBoundary.of(credits -> credits >= wins, FROM).orElseThrow();

        assertThat(boundary).isGreaterThanOrEqualTo(wins).isLessThanOrEqualTo(wins + wins / 20 + 1);
    }

    @Test
    void aDefenceThatLosesWithEveryPurseSearchedHasNoBoundary() {
        assertThat(CreditBoundary.of(_ -> false, FROM)).isEmpty();
    }

    @Test
    void aDefenceThatWinsWithAnyPurseNeedsOneCredit() {
        assertThat(CreditBoundary.of(_ -> true, FROM)).hasValue(1);
    }
}
