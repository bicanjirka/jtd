package td.wave;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PaySharesTest {

    private static List<Integer> sharesOf(int target, int... prices) {
        PayShares from = PayShares.of(target, Arrays.stream(prices).sum());
        List<Integer> shares = new ArrayList<>();
        for (int price : prices) {
            shares.add(from.share(price));
            from = from.after(price);
        }
        return shares;
    }

    @Test
    void belowTheirWorthTheEnemiesShareTheTargetExactlyAndNothingIsAdded() {
        List<Integer> shares = sharesOf(7, 3, 3, 3, 3);

        assertThat(shares).containsExactly(1, 2, 2, 2);
        assertThat(PayShares.of(7, 12).clearBonus()).isZero();
    }

    @Test
    void atOrAboveTheirWorthEachPaysItsPriceAndTheRestIsAddedForAClearRound() {
        assertThat(sharesOf(12, 3, 4, 5)).containsExactly(3, 4, 5);
        assertThat(PayShares.of(12, 12).clearBonus()).isZero();
        assertThat(sharesOf(20, 3, 4, 5)).containsExactly(3, 4, 5);
        assertThat(PayShares.of(20, 12).clearBonus()).isEqualTo(8);
    }

    @Test
    void enemiesWorthNothingShareNothingAndTheWholeTargetIsAddedForAClearRound() {
        assertThat(sharesOf(9, 0, 0)).containsExactly(0, 0);
        assertThat(PayShares.of(9, 0).clearBonus()).isEqualTo(9);
    }

    @Test
    void aTargetOfNothingPaysNothing() {
        assertThat(sharesOf(0, 3, 4)).containsExactly(0, 0);
        assertThat(PayShares.of(0, 7).clearBonus()).isZero();
    }

    @Test
    void theSharesOfALargeRoundStillAddUpToTheTarget() {
        int[] prices = new int[2000];
        Arrays.fill(prices, 1_000_000);

        assertThat(sharesOf(RoundDefinition.MOST_PAY - 1, prices).stream().mapToInt(Integer::intValue).sum())
                .isEqualTo(RoundDefinition.MOST_PAY - 1);
    }
}
