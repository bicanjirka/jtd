package td.ui.being;

import org.junit.jupiter.api.Test;
import td.ui.paint.SceneLight;

import java.awt.image.BufferedImage;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class PictureShelfTest {

    private static PictureKey keyOf(int art) {
        return PictureKey.of(art, Placement.at(0f, 0f, 1f, 0, 32, 0L), Skin.SOLID, SceneLight.none(), 16);
    }

    private static Picture pictureOf(int pixels) {
        return new Picture(new BufferedImage(pixels, 1, BufferedImage.TYPE_INT_ARGB_PRE), 0, 0);
    }

    @Test
    void theLeastRecentlyShownPictureIsDroppedFirst() {
        PictureShelf shelf = new PictureShelf(300);
        shelf.keep(keyOf(1), pictureOf(100));
        shelf.keep(keyOf(2), pictureOf(100));
        shelf.keep(keyOf(3), pictureOf(100));
        shelf.shown(keyOf(1));

        shelf.keep(keyOf(4), pictureOf(100));

        assertThat(IntStream.rangeClosed(1, 4).filter(art -> shelf.shown(keyOf(art)).isEmpty())).containsExactly(2);
    }

    @Test
    void aPictureJustDrawnIsNeverDropped() {
        PictureShelf shelf = new PictureShelf(100);
        shelf.keep(keyOf(1), pictureOf(50));
        Picture larger = pictureOf(200);

        shelf.keep(keyOf(2), larger);

        assertThat(shelf.shown(keyOf(2))).containsSame(larger);
    }
}
