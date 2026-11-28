package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.DamageUnits;
import td.util.TickRate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class TowerAccountTest {

    private static final int SECOND = Math.round(TickRate.TICKS_PER_SECOND);

    @Test
    void theRateIsWhatWasDealtOverTheSpanFromFirstToLastDamage() {
        TowerAccount tally = TowerAccount.none().hit(1000, false, 1, 100).hit(1000, false, 1, 100 + 2 * SECOND);

        double rate = tally.pointsPerSecondIn(1).orElseThrow();

        assertThat(rate).isCloseTo(DamageUnits.inPoints(1000) / 2f, within(0.01));
    }

    @Test
    void aSteadyBeatReadsWhatItDealsHoweverFewHitsHaveLanded() {
        int beat = 2 * SECOND;
        TowerAccount tally = TowerAccount.none().hit(1000, false, 1, 100);
        double truth = DamageUnits.inPoints(1000) / 2.0;

        for (int hit = 1; hit <= 9; hit++) {
            tally = tally.hit(1000, false, 1, 100 + hit * beat);

            assertThat(tally.pointsPerSecondIn(1).orElseThrow()).isCloseTo(truth, within(0.01));
        }
    }

    @Test
    void everyHitOfTheFirstVolleyOpensTheSpanAndEveryHitOfALaterOneCounts() {
        TowerAccount firstVolley = TowerAccount.none().hit(1000, false, 1, 100).hit(1000, false, 1, 100).hit(1000, false, 1, 100);

        TowerAccount tally = firstVolley.hit(1000, false, 1, 100 + SECOND).hit(1000, false, 1, 100 + SECOND).hit(1000, false, 1, 100 + SECOND);

        assertThat(tally.pointsPerSecondIn(1).orElseThrow()).isCloseTo(DamageUnits.inPoints(3000), within(0.01));
    }

    @Test
    void hitsCloserThanASecondGiveNoRate() {
        TowerAccount tally = TowerAccount.none().hit(1000, false, 1, 100).hit(1000, false, 1, 100 + SECOND - 1);

        assertThat(tally.pointsPerSecondIn(1)).isEmpty();
    }

    @Test
    void aLaterWaveHidesTheRateOfTheOneBeforeUntilItHasItsOwn() {
        TowerAccount last = TowerAccount.none().hit(1000, false, 1, 100).hit(1000, false, 1, 100 + SECOND);

        assertThat(last.pointsPerSecondIn(2)).isEmpty();
    }

    @Test
    void damageInALaterWaveStartsTheTallyOver() {
        TowerAccount tally = TowerAccount.none().hit(9000, false, 1, 100).hit(9000, false, 1, 100 + SECOND)
                .hit(1000, false, 2, 500).hit(1000, false, 2, 500 + SECOND);

        double rate = tally.pointsPerSecondIn(2).orElseThrow();

        assertThat(rate).isCloseTo(DamageUnits.inPoints(1000), within(0.01));
    }
}
