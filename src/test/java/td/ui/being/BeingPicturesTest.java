package td.ui.being;

import org.junit.jupiter.api.Test;
import td.ui.paint.FirstSightAllowance;
import td.ui.paint.SceneLight;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.assertj.core.api.Assertions.assertThat;

class BeingPicturesTest {

    private static final int FACINGS = 32;
    private static final int SIZE = 80;
    private static final long ROOMY = 1_000_000L;
    /** A head far ahead of the body, so every facing paints differently. */
    private static final Being LOPSIDED = new BeingSketch().ball(0, 0, 0.5, 0.5, Color.GRAY).ball(1.4, 0, 0.5, 0.3, Color.RED)
            .done();

    /** The pixels of {@code art} turned to {@code facing} in {@code coat}, as {@code pictures} paints it on an empty board. */
    private static int[] paintedAt(BeingPictures pictures, int art, int facing, Coat coat) {
        BufferedImage board = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = board.createGraphics();
        pictures.paint(g2, art, Placement.at(SIZE / 2f, SIZE / 2f, 12f, facing, FACINGS), coat, SceneLight.none(), 1f);
        g2.dispose();
        return board.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
    }

    private static int[] paintedAt(BeingPictures pictures, int art, int facing) {
        return paintedAt(pictures, art, facing, Skin.SOLID);
    }

    @Test
    void aMissPastTheAllowanceIsAnsweredByTheNearestKeptFacing() {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(ROOMY, ROOMY, allowance);
        int art = pictures.art(LOPSIDED, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, art, 3);
        paintedAt(pictures, art, 12);
        allowance.open(0L);

        int[] answered = paintedAt(pictures, art, 5);

        assertThat(answered).isEqualTo(paintedAt(pictures, art, 3));
    }

    @Test
    void aPictureThatWouldPassTheAllowanceWaits() {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(ROOMY, ROOMY, allowance);
        int art = pictures.art(LOPSIDED, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, art, 3);
        allowance.open(2L);
        allowance.spend(1L);

        int[] answered = paintedAt(pictures, art, 5);

        assertThat(answered).isEqualTo(paintedAt(pictures, art, 3));
    }

    @Test
    void aCoatedPictureMissedPastTheAllowanceFallsBackToTheSolidPicture() {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(ROOMY, ROOMY, allowance);
        int art = pictures.art(LOPSIDED, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, art, 3);
        allowance.open(0L);

        int[] answered = paintedAt(pictures, art, 5, new Rimmed(0xFFD040));

        assertThat(answered).isEqualTo(paintedAt(pictures, art, 3));
    }

    @Test
    void coatedPicturesNeverEvictAnUncoatedOne() {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(1L, 1L, allowance);
        int art = pictures.art(LOPSIDED, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, art, 3);
        for (int facing = 0; facing < FACINGS; facing++) {
            paintedAt(pictures, art, facing, new Rimmed(0xFFD040));
            paintedAt(pictures, art, facing, new Halo(0x40D0FF, 2));
        }
        allowance.open(0L);

        int[] answered = paintedAt(pictures, art, 5);

        assertThat(answered).isEqualTo(paintedAt(pictures, art, 3));
    }
}
