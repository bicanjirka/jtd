package td.ui.paint;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class StampShelfTest {

    private static StampShelf.Stamp stampOf(int pixels) {
        return new StampShelf.Stamp(new BufferedImage(pixels, 1, BufferedImage.TYPE_INT_ARGB_PRE), 0, 0);
    }

    @Test
    void stampsPastThePixelBudgetAreDroppedLeastLatelyShownFirstThoughFewerThanTheCount() {
        StampShelf<Integer> shelf = new StampShelf<>(100, 300);
        shelf.keep(1, stampOf(100));
        shelf.keep(2, stampOf(100));
        shelf.keep(3, stampOf(100));
        shelf.shown(1);

        shelf.keep(4, stampOf(150));

        assertThat(IntStream.rangeClosed(1, 4).filter(look -> shelf.shown(look).isEmpty())).containsExactly(2, 3);
    }
}
