package td.ui.board;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import td.board.BoardGround;
import td.board.BoardLight;
import td.board.GroundMotif;
import td.cell.CellHighlight;
import td.fixtures.BoardFixtures;
import td.fixtures.KeptPicturesExtension;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.tower.ComposedTower;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.sniper.SniperTower;
import td.ui.paint.KeptPatches;
import td.ui.paint.SceneLight;
import td.ui.render.BoardDark;
import td.ui.render.FootingLight;
import td.ui.render.RenderFrame;
import td.ui.render.TowerGroundDraw;
import td.ui.render.TowerShadowDraw;
import td.ui.tower.ZonePainter;
import td.world.GameWorld;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@ExtendWith(KeptPicturesExtension.class)
class GroundPainterTest {

    private static final int FLOOR = 0x102030;
    private static final BoardGround PALE = BoardGround.floor(0xC0C0C0);
    private static final BoardGround PAVED = BoardGround.of(FLOOR, GroundMotif.FLAGSTONES, 0xA0B0C0);

    private static final GroundMoods.Spread AT_ONCE = GroundMoods.Spread.of(Optional.empty());

    private final GroundPainter painter = newPainter();

    private static GroundPainter newPainter() {
        return new GroundPainter(new ZonePainter(new KeptPatches()));
    }

    private static BufferedImage canvas(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    }

    private static int rgb(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) & 0xFFFFFF;
    }

    /** {@code canvas} with the ground painted on it under {@code zoom} and {@code shift}, as a board's graphics is. */
    private void paintOn(BufferedImage canvas, BoardGround ground, double zoom, int shift) {
        Graphics2D g2 = canvas.createGraphics();
        try {
            g2.translate(shift, shift);
            g2.scale(zoom, zoom);
            this.painter.paint(g2, GroundPainter.Layout.of(ground, 32, 64, 64), cover(List.of()), BoardDark.none(), SceneLight.none(), AT_ONCE);
        } finally {
            g2.dispose();
        }
    }

    @Test
    void itFillsTheBoardAtItsZoomAndLeavesTheRestAlone() {
        BufferedImage canvas = canvas(200, 200);

        this.paintOn(canvas, BoardGround.floor(FLOOR), 2, 10);

        assertThat(rgb(canvas, 10, 10)).isEqualTo(FLOOR);
        assertThat(rgb(canvas, 137, 137)).isEqualTo(FLOOR);
        assertThat(rgb(canvas, 9, 9)).isZero();
        assertThat(rgb(canvas, 138, 138)).isZero();
    }

    @Test
    void itLeavesTheGraphicsAsItFoundIt() {
        BufferedImage canvas = canvas(100, 100);
        Graphics2D g2 = canvas.createGraphics();
        g2.scale(1.5, 1.5);
        var before = g2.getTransform();

        this.painter.paint(g2, GroundPainter.Layout.of(PAVED, 32, 64, 64), cover(List.of()), BoardDark.none(), SceneLight.none(), AT_ONCE);

        assertThat(g2.getTransform()).isEqualTo(before);
        g2.dispose();
    }

    @Test
    void aMotifDrawsMarksOverTheFloor() {
        BufferedImage canvas = canvas(64, 64);

        this.paintOn(canvas, PAVED, 1, 0);

        boolean anyMark = false;
        for (int x = 0; x < 64 && !anyMark; x++) {
            for (int y = 0; y < 64 && !anyMark; y++) {
                anyMark = rgb(canvas, x, y) != FLOOR;
            }
        }
        assertThat(anyMark).isTrue();
    }

    /** The board as a pale floor and a frame's settled towers' shadows paint it, through this test's one painter. */
    private BufferedImage groundOf(RenderFrame frame) {
        BufferedImage canvas = canvas(frame.maxX(), frame.maxY());
        Graphics2D g2 = canvas.createGraphics();
        try {
            this.painter.paint(g2, GroundPainter.Layout.of(PALE, frame.scale(), frame.maxX(), frame.maxY()),
                    GroundCover.of(frame), BoardDark.none(), SceneLight.of(PALE.light()), AT_ONCE);
        } finally {
            g2.dispose();
        }
        return canvas;
    }

    private static int[] pixelsOf(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    @Test
    void aPlacedTowersShadowJoinsTheKeptGroundAndASoldOnesLeavesIt() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 6, 6);
        BoardRenderer renderer = new BoardRenderer(world, CellHighlight::none, Optional::empty, List::of, () -> 0);
        int foot = BoardFixtures.cellCenter(2);
        int bare = rgb(this.groundOf(renderer.buildFrame(0, 0.0, 0.0)), foot, foot);
        Tower tower = TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 2, 2);

        world.towers().add(tower);
        int placed = rgb(this.groundOf(renderer.buildFrame(0, 0.0, 0.0)), foot, foot);
        world.towers().sell(tower);
        int sold = rgb(this.groundOf(renderer.buildFrame(0, 0.0, 0.0)), foot, foot);

        assertThat(placed).isNotEqualTo(bare);
        assertThat(sold).isEqualTo(bare);
    }

    @Test
    void aTowerCastsOneShadowWhileItLandsAndOnceItHasSettled() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 6, 6);
        BoardRenderer renderer = new BoardRenderer(world, CellHighlight::none, Optional::empty, List::of, () -> 0);
        ComposedTower<SniperTower> tower = TowerFixtures.sniper(world, 2, 2);
        world.towers().add(tower);
        tower.beginTick(1);

        RenderFrame landing = renderer.buildFrame(1, 0.0, 0.0);
        RenderFrame settled = renderer.buildFrame(1_000, 0.0, 0.0);

        assertThat(shadowsCast(landing)).isEqualTo(1);
        assertThat(shadowsCast(settled)).isEqualTo(1);
        assertThat(landing.shadows()).isEmpty();
    }

    /** The shadows a frame has painted: those its towers' ground lays as they move, and those the kept ground holds. */
    private static long shadowsCast(RenderFrame frame) {
        return frame.scene().stream().filter(TowerGroundDraw.class::isInstance).map(TowerGroundDraw.class::cast)
                .filter(TowerGroundDraw::castsShadow).count() + frame.shadows().size();
    }

    @Test
    void everyChangeToWhatAShadowReadsLaysTheGroundAnew() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 6, 6);
        world.towers().add(TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 2, 2));
        TowerShadowDraw shadow = new BoardRenderer(world, CellHighlight::none, Optional::empty, List::of, () -> 0).buildFrame(0, 0.0, 0.0).shadows()
                .getFirst();
        GroundPainter.Layout layout = GroundPainter.Layout.of(BoardGround.floor(FLOOR), BoardFixtures.SCALE, 192, 192);
        GroundPainter.Layout otherLight = GroundPainter.Layout.of(BoardGround.floor(FLOOR)
                .withLight(BoardLight.of(0xffffff, 0x400000, 0)), BoardFixtures.SCALE, 192, 192);
        int[] first = pixelsOf(painted(this.painter, layout, List.of(shadow), 1));
        List<List<TowerShadowDraw>> changes = List.of(
                List.of(new TowerShadowDraw(shadow.tier() + 1, shadow.centerX(), shadow.centerY(), FootingLight.DARK)),
                List.of(new TowerShadowDraw(shadow.tier(), shadow.centerX(), shadow.centerY(), FootingLight.CLOSED)),
                List.of(new TowerShadowDraw(shadow.tier(), shadow.centerX() + 32, shadow.centerY(), FootingLight.DARK)),
                List.of(shadow, new TowerShadowDraw(shadow.tier(), 144, 144, FootingLight.DARK)));

        List<int[]> changed = changes.stream()
                .map(shadows -> pixelsOf(painted(this.painter, layout, shadows, 1))).toList();
        int[] relit = pixelsOf(painted(this.painter, otherLight, List.of(shadow), 1));
        int[] back = pixelsOf(painted(this.painter, layout, List.of(shadow), 1));

        assertThat(changed).allSatisfy(pixels -> assertThat(pixels).isNotEqualTo(first));
        assertThat(relit).isNotEqualTo(first);
        assertThat(back).isEqualTo(first);
    }

    @Test
    void aGroundLaidAnewWhereShadowsChangedMatchesOneLaidWhole() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 6, 6);
        world.towers().add(TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 2, 2));
        TowerShadowDraw shadow = new BoardRenderer(world, CellHighlight::none, Optional::empty, List::of, () -> 0).buildFrame(0, 0.0, 0.0).shadows()
                .getFirst();
        GroundPainter.Layout layout = GroundPainter.Layout.of(PALE, BoardFixtures.SCALE, 192, 192);
        List<TowerShadowDraw> row = List.of(at(shadow, 48, FootingLight.DARK), at(shadow, 80, FootingLight.DARK), at(shadow, 112, FootingLight.CLOSED),
                at(shadow, 144, FootingLight.DARK));
        List<TowerShadowDraw> changed = List.of(at(shadow, 48, FootingLight.DARK), at(shadow, 80, FootingLight.CLOSED), at(shadow, 144, FootingLight.DARK));
        painted(this.painter, layout, row, 2.5);

        int[] inPart = pixelsOf(painted(this.painter, layout, changed, 2.5));
        int[] whole = pixelsOf(painted(newPainter(), layout, changed, 2.5));

        assertThat(inPart).isEqualTo(whole);
    }

    @Test
    @Timeout(10)
    void theGroundAskedForLastIsHandedOverWholeWhateverWasAskedForBefore() {
        GroundPainter.Layout given = GroundPainter.Layout.of(PALE, 32, 640, 480);
        GroundPainter.Layout asked = GroundPainter.Layout.of(PAVED, 32, 640, 480);
        this.isLaid(given);

        boolean atOnce = this.isLaid(asked);
        this.awaitLaid(asked);

        assertThat(atOnce).isFalse();
        assertThat(pixelsOf(painted(this.painter, asked, List.of(), 1))).isEqualTo(pixelsOf(painted(newPainter(), asked, List.of(), 1)));
        assertThat(this.isLaid(asked)).isTrue();
        assertThat(this.isLaid(given)).isFalse();
    }

    @Test
    @Timeout(10)
    void aGroundThatCannotBeCutAheadIsLeftToThePaintAndNotWaitedForForEver() {
        GroundPainter.Layout tooLarge = GroundPainter.Layout.of(PALE, 32, 100_000, 100_000);

        assertThatCode(() -> this.awaitLaid(tooLarge)).doesNotThrowAnyException();
    }

    private void awaitLaid(GroundPainter.Layout layout) {
        while (!this.isLaid(layout)) {
            Thread.onSpinWait();
        }
    }

    private boolean isLaid(GroundPainter.Layout layout) {
        return this.painter.isLaid(layout, new AffineTransform(), canvas(1, 1).createGraphics().getDeviceConfiguration());
    }

    /** {@code layout} with {@code shadows} on it, as {@code painter} paints it at {@code zoom}. */
    private static BufferedImage painted(GroundPainter painter, GroundPainter.Layout layout, List<TowerShadowDraw> shadows, double zoom) {
        BufferedImage canvas = canvas((int) (layout.width() * zoom), (int) (layout.height() * zoom));
        Graphics2D g2 = canvas.createGraphics();
        try {
            g2.scale(zoom, zoom);
            painter.paint(g2, layout, cover(shadows), BoardDark.none(), SceneLight.of(layout.ground().light()), AT_ONCE);
        } finally {
            g2.dispose();
        }
        return canvas;
    }

    private static GroundCover cover(List<TowerShadowDraw> shadows) {
        return new GroundCover(shadows, List.of());
    }

    private static TowerShadowDraw at(TowerShadowDraw shadow, float x, FootingLight light) {
        return new TowerShadowDraw(shadow.tier(), x, shadow.centerY(), light);
    }
}
