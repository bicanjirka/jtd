package td.ui.enemy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import td.ui.render.Ledger;

import java.util.function.ToDoubleBiFunction;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GrandmasterArtTest {

    /** Squares each way of the stretch of board looked at: far more than their order has places. */
    private static final int SQUARES = 120;

    /** The share of the board's squares that {@code taken} says have turned. */
    private static double shareTurned(ToDoubleBiFunction<Integer, Integer> taken) {
        return IntStream.range(0, SQUARES * SQUARES).mapToDouble(at -> taken.applyAsDouble(at / SQUARES, at % SQUARES)).sum()
                / (SQUARES * SQUARES);
    }

    @ParameterizedTest
    @CsvSource({"0, 0.5", "0.03, 1", "0.25, 0.8", "0.5, 0.5", "0.5, 0", "0.75, 0.3", "0.97, 0.6", "1, 0.25"})
    void theSquaresEachDamageTypeTookComeToItsShareOfTheLedger(float filled, float physical) {
        Ledger ledger = new Ledger(filled, physical);

        double tookPhysical = shareTurned((i, j) -> GrandmasterArt.physicalOn(ledger, i, j));
        double tookMagic = shareTurned((i, j) -> GrandmasterArt.magicOn(ledger, i, j));

        assertThat(tookPhysical).isCloseTo(filled * physical, within(0.01));
        assertThat(tookMagic).isCloseTo(filled * (1 - physical), within(0.01));
    }

    @Test
    void noSquareIsTakenByBothDamageTypesAtOnce() {
        double most = IntStream.rangeClosed(0, 20).boxed().flatMap(fill -> IntStream.rangeClosed(0, 10)
                        .mapToObj(mix -> new Ledger(fill / 20f, mix / 10f)))
                .mapToDouble(ledger -> IntStream.range(0, SQUARES * SQUARES)
                        .mapToDouble(at -> GrandmasterArt.physicalOn(ledger, at / SQUARES, at % SQUARES)
                                + GrandmasterArt.magicOn(ledger, at / SQUARES, at % SQUARES)).max().orElse(0))
                .max().orElse(0);

        assertThat(most).isLessThanOrEqualTo(1.0001);
    }
}
