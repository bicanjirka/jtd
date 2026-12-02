package td.ui.being;

import org.junit.jupiter.api.Test;
import td.ui.paint.SceneLight;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.assertj.core.api.Assertions.assertThat;

class BeingPicturesTest {

    private static final int FACINGS = 32;
    private static final int SIZE = 80;

    /** The pixels of {@code art} turned to {@code facing}, as {@code pictures} paints it on an empty board. */
    private static int[] paintedAt(BeingPictures pictures, int art, int facing) {
        BufferedImage board = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = board.createGraphics();
        pictures.paint(g2, art, Placement.at(SIZE / 2f, SIZE / 2f, 12f, facing, FACINGS, 1L), Skin.SOLID, SceneLight.none(), 1f);
        g2.dispose();
        return board.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
    }

    @Test
    void aMissPastTheAllowanceIsAnsweredByTheNearestKeptFacing() {
        // A head far ahead of the body, so every facing paints differently.
        Being lopsided = new BeingSketch().ball(0, 0, 0.5, 0.5, Color.GRAY).ball(1.4, 0, 0.5, 0.3, Color.RED).done();
        BeingPictures pictures = new BeingPictures(1_000_000L);
        int art = pictures.art(lopsided);
        pictures.beginPaint();
        paintedAt(pictures, art, 3);
        paintedAt(pictures, art, 12);
        pictures.beginPaint(0L);

        int[] answered = paintedAt(pictures, art, 5);

        assertThat(answered).isEqualTo(paintedAt(pictures, art, 3));
    }
}
