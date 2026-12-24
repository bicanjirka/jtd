package td.ui.being;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import td.ui.paint.FirstSightAllowance;
import td.ui.paint.SceneLight;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class BeingPicturesTest {

    private static final int FACINGS = 32;
    private static final int SIZE = 80;
    private static final long ROOMY = 1_000_000L;
    /** A head far ahead of the body, so every facing paints differently. */
    private static final Being LOPSIDED = new BeingSketch().ball(0, 0, 0.5, 0.5, Color.GRAY).ball(1.4, 0, 0.5, 0.3, Color.RED)
            .done();
    /** The same being a step on, and two steps on. */
    private static final Being STEPPED = new BeingSketch().ball(0, 0, 0.5, 0.5, Color.GRAY).ball(1.2, 0.3, 0.5, 0.3, Color.RED)
            .done();
    private static final Being STEPPED_TWICE = new BeingSketch().ball(0, 0, 0.5, 0.5, Color.GRAY)
            .ball(1, 0.6, 0.5, 0.3, Color.RED).done();

    /**
     * The pixels of {@code art} turned to {@code facing} in {@code coat}, as {@code pictures} paints it on an empty board;
     * while it waits {@code likest} may stand in for it, the likest first.
     */
    private static int[] paintedAt(BeingPictures pictures, BeingArt art, int facing, Coat coat, BeingArt... likest) {
        BufferedImage board = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = board.createGraphics();
        pictures.paint(g2, art, Placement.at(SIZE / 2f, SIZE / 2f, 12f, facing, FACINGS), coat, SceneLight.none(), 1f,
                likest);
        g2.dispose();
        return board.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
    }

    private static int[] paintedAt(BeingPictures pictures, BeingArt art, int facing) {
        return paintedAt(pictures, art, facing, Skin.SOLID);
    }

    @Test
    void aMissPastTheAllowanceIsAnsweredByTheNearestKeptFacing() {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(ROOMY, ROOMY, allowance);
        BeingArt art = pictures.art(LOPSIDED, 1L);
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
        BeingArt art = pictures.art(LOPSIDED, 1L);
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
        BeingArt art = pictures.art(LOPSIDED, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, art, 3);
        allowance.open(0L);

        int[] answered = paintedAt(pictures, art, 5, Heat.of(1f, false));

        assertThat(answered).isEqualTo(paintedAt(pictures, art, 3));
    }

    @Test
    void coatedPicturesNeverEvictAnUncoatedOne() {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(1L, 1L, allowance);
        BeingArt art = pictures.art(LOPSIDED, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, art, 3);
        for (int facing = 0; facing < FACINGS; facing++) {
            paintedAt(pictures, art, facing, new Flat(0xFFD040));
            paintedAt(pictures, art, facing, new Halo(0x40D0FF, 2));
        }
        allowance.open(0L);

        int[] answered = paintedAt(pictures, art, 5);

        assertThat(answered).isEqualTo(paintedAt(pictures, art, 3));
    }

    @ParameterizedTest
    @MethodSource("coats")
    void aMissPastTheAllowanceIsAnsweredByTheLikestPoseKeptAtTheSameFacing(Coat coat) {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(ROOMY, ROOMY, allowance);
        BeingArt art = pictures.art(LOPSIDED, 1L);
        BeingArt neverShown = pictures.art(STEPPED, 1L);
        BeingArt shown = pictures.art(STEPPED_TWICE, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, art, 4, coat);
        paintedAt(pictures, shown, 5, coat);
        allowance.open(0L);

        int[] answered = paintedAt(pictures, art, 5, coat, neverShown, shown);

        assertThat(answered).isEqualTo(paintedAt(pictures, shown, 5, coat));
    }

    @ParameterizedTest
    @MethodSource("coats")
    void itsOwnPoseTurnedAnotherWayStandsInBeforeAnotherPoseTurnedAnotherWay(Coat coat) {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(ROOMY, ROOMY, allowance);
        BeingArt art = pictures.art(LOPSIDED, 1L);
        BeingArt like = pictures.art(STEPPED, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, art, 9, coat);
        paintedAt(pictures, like, 4, coat);
        allowance.open(0L);

        int[] answered = paintedAt(pictures, art, 5, coat, like);

        assertThat(answered).isEqualTo(paintedAt(pictures, art, 9, coat));
    }

    @ParameterizedTest
    @MethodSource("coats")
    void anotherPoseTurnedAnotherWayStandsInForOneNeverShown(Coat coat) {
        FirstSightAllowance allowance = new FirstSightAllowance();
        BeingPictures pictures = new BeingPictures(ROOMY, ROOMY, allowance);
        BeingArt art = pictures.art(LOPSIDED, 1L);
        BeingArt like = pictures.art(STEPPED, 1L);
        allowance.open(Long.MAX_VALUE);
        paintedAt(pictures, like, 4, coat);
        allowance.open(0L);

        int[] answered = paintedAt(pictures, art, 5, coat, like);

        assertThat(answered).isEqualTo(paintedAt(pictures, like, 4, coat));
    }

    private static Stream<Coat> coats() {
        List<Coat> coats = List.of(Skin.SOLID, Skin.GHOST, new Halo(0x40D0FF, 2), new Edged(0xFFD040, 0x806020, 4, 8),
                new Rimmed(0xFFD040), Heat.of(1f, false), Lit.toward(0), new Flat(0xFFD040));
        assertThat(coats).extracting(Object::getClass).as("a coat of every kind").contains(Coat.class.getPermittedSubclasses());
        return coats.stream();
    }
}
