package td.ui.number;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NumberSlotsTest {

    @Test
    void aNumberBornOnAnotherIsMovedAsideUntilItIsClear() {
        float[] taken = {100f, 50f, 10f, 6f, 106f, 50f, 10f, 6f};

        float x = NumberSlots.clearOf(100f, 50f, 10f, 6f, taken, 2);

        for (int i = 0; i < 2; i++) {
            boolean apartSideways = Math.abs(x - taken[i * 4]) >= 10f;
            assertThat(apartSideways).as("clear of number %d", i).isTrue();
        }
    }

    @Test
    void aNumberBornInTheClearStaysWhereItWasWanted() {
        float[] taken = {100f, 50f, 10f, 6f};

        float x = NumberSlots.clearOf(140f, 50f, 10f, 6f, taken, 1);

        assertThat(x).isEqualTo(140f);
    }
}
