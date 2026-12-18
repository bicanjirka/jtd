package td.ui.number;

import org.junit.jupiter.api.Test;
import td.ui.render.DamageNumberDraw;
import td.ui.render.NumberSize;
import td.ui.render.NumberTint;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class DamageNumberPainterTest {

    private static final int CELL = 32;
    private static final float SHARE = 0.2f;
    private static final float LEAST = 10f;

    private static DamageNumberDraw number(NumberSize size) {
        return new DamageNumberDraw(42, false, NumberTint.PHYSICAL, size, 0f, 0f, SHARE, LEAST, 1f);
    }

    @Test
    void aNumberIsAShareOfTheCellNeverUnderItsLeastHeightOnScreenAndACritKeepsItsLead() {
        for (double zoom : new double[] {0.5, 1, 2, 3}) {
            float regular = DamageNumberPainter.height(number(NumberSize.REGULAR), CELL, zoom);
            float crit = DamageNumberPainter.height(number(NumberSize.LARGE), CELL, zoom);
            float shield = DamageNumberPainter.height(number(NumberSize.SMALL), CELL, zoom);
            double shareOnScreen = SHARE * CELL * zoom;

            assertThat(regular * zoom).as("regular at %sx", zoom).isCloseTo(Math.max(LEAST, shareOnScreen),
                    within(1e-3));
            assertThat(shield * zoom).as("shield at %sx", zoom).isGreaterThanOrEqualTo(LEAST - 1e-3);
            assertThat(crit).as("crit at %sx", zoom).isCloseTo(regular * NumberSize.LARGE.scale(), within(1e-4f));
        }
    }
}
