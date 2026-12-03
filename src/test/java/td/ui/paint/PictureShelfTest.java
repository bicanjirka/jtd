package td.ui.paint;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class PictureShelfTest {

    private static Picture pictureOf(int pixels) {
        return new Picture(new BufferedImage(pixels, 1, BufferedImage.TYPE_INT_ARGB_PRE), 0, 0);
    }

    @Test
    void picturesPastThePixelBudgetAreDroppedLeastLatelyShownFirstThoughFewerThanTheCount() {
        PictureShelf<Integer> shelf = PictureShelf.of(100, 300);
        shelf.keep(1, pictureOf(100));
        shelf.keep(2, pictureOf(100));
        shelf.keep(3, pictureOf(100));
        shelf.shown(1);

        shelf.keep(4, pictureOf(150));

        assertThat(IntStream.rangeClosed(1, 4).filter(look -> shelf.shown(look).isEmpty())).containsExactly(2, 3);
    }

    @Test
    void picturesPastTheCountAreDroppedLeastLatelyShownFirst() {
        PictureShelf<Integer> shelf = PictureShelf.of(2, Long.MAX_VALUE);
        shelf.keep(1, pictureOf(1));
        shelf.keep(2, pictureOf(1));
        shelf.shown(1);

        shelf.keep(3, pictureOf(1));

        assertThat(IntStream.rangeClosed(1, 3).filter(look -> shelf.shown(look).isEmpty())).containsExactly(2);
    }

    @Test
    void aPictureJustKeptIsNeverDropped() {
        PictureShelf<Integer> shelf = PictureShelf.ofPixels(100);
        shelf.keep(1, pictureOf(50));
        Picture larger = pictureOf(200);

        shelf.keep(2, larger);

        assertThat(shelf.shown(2)).containsSame(larger);
    }
}
