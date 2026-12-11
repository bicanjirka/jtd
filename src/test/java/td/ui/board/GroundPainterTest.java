package td.ui.board;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import td.board.BoardGround;
import td.board.BoardLight;
import td.board.BoardMood;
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
import td.ui.paint.SceneLight;
import td.ui.render.BoardDark;
import td.ui.render.RenderFrame;
import td.ui.render.TowerGroundDraw;
import td.ui.render.TowerShadowDraw;
import td.world.GameWorld;

import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(KeptPicturesExtension.class)
class GroundPainterTest {

    private static final int FLOOR = 0x102030;
    private static final BoardGround PALE = BoardGround.floor(0xC0C0C0);
    private static final BoardGround COMB = BoardGround.of(FLOOR, GroundMotif.COMB, 0xA0B0C0);

    private final GroundPainter painter = new GroundPainter();

    private static BufferedImage canvas(int width, int height) {
        return new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    }

    private static GraphicsConfiguration configurationOf(BufferedImage canvas) {
        Graphics2D g2 = canvas.createGraphics();
        try {
            return g2.getDeviceConfiguration();
        } finally {
            g2.dispose();
        }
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
            this.painter.paint(g2, GroundPainter.Layout.of(ground, 32, 64, 64), List.of(), BoardDark.none(), SceneLight.none());
        } finally {
            g2.dispose();
        }
    }

    @Test
    void theSameLayoutKeepsItsImage() {
        GraphicsConfiguration configuration = configurationOf(canvas(1, 1));
        BufferedImage first = this.painter.imageFor(GroundPainter.Layout.of(COMB, 32, 64, 64), configuration);

        assertThat(this.painter.imageFor(GroundPainter.Layout.of(COMB, 32, 64, 64), configuration)).isSameAs(first);
    }

    @Test
    void anotherZoomOrGroundBuildsANewImage() {
        GraphicsConfiguration configuration = configurationOf(canvas(1, 1));
        GroundPainter.Layout unzoomed = GroundPainter.Layout.of(COMB, 32, 64, 64);
        BufferedImage first = this.painter.imageFor(unzoomed, configuration);

        BufferedImage zoomed = this.painter.imageFor(unzoomed.withZoom(1.5, 1.5), configuration);
        BufferedImage plain = this.painter.imageFor(GroundPainter.Layout.of(BoardGround.floor(FLOOR), 32, 64, 64).withZoom(1.5, 1.5),
                configuration);

        assertThat(zoomed).isNotSameAs(first);
        assertThat(zoomed.getWidth()).isEqualTo(96);
        assertThat(plain).isNotSameAs(zoomed);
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

        this.painter.paint(g2, GroundPainter.Layout.of(COMB, 32, 64, 64), List.of(), BoardDark.none(), SceneLight.none());

        assertThat(g2.getTransform()).isEqualTo(before);
        g2.dispose();
    }

    @Test
    void aMotifDrawsMarksOverTheFloor() {
        BufferedImage canvas = canvas(64, 64);

        this.paintOn(canvas, COMB, 1, 0);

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
                    frame.shadows(), BoardDark.none(), SceneLight.of(PALE.light()));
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
        BoardRenderer renderer = new BoardRenderer(world, CellHighlight::none, List::of, () -> 0);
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
        BoardRenderer renderer = new BoardRenderer(world, CellHighlight::none, List::of, () -> 0);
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
        TowerShadowDraw shadow = new BoardRenderer(world, CellHighlight::none, List::of, () -> 0).buildFrame(0, 0.0, 0.0).shadows()
                .getFirst();
        GraphicsConfiguration configuration = configurationOf(canvas(1, 1));
        GroundPainter.Layout layout = GroundPainter.Layout.of(BoardGround.floor(FLOOR), BoardFixtures.SCALE, 192, 192);
        GroundPainter.Layout otherLight = GroundPainter.Layout.of(BoardGround.floor(FLOOR)
                .withLight(BoardLight.of(0xffffff, 0x400000, 0)), BoardFixtures.SCALE, 192, 192);
        SceneLight light = SceneLight.of(layout.ground().light());
        int[] first = pixelsOf(this.painter.imageFor(layout, laying(List.of(shadow)), light, configuration));
        List<List<TowerShadowDraw>> changes = List.of(
                List.of(new TowerShadowDraw(shadow.tier() + 1, shadow.centerX(), shadow.centerY(), false)),
                List.of(new TowerShadowDraw(shadow.tier(), shadow.centerX(), shadow.centerY(), true)),
                List.of(new TowerShadowDraw(shadow.tier(), shadow.centerX() + 32, shadow.centerY(), false)),
                List.of(shadow, new TowerShadowDraw(shadow.tier(), 144, 144, false)));

        List<int[]> changed = changes.stream()
                .map(shadows -> pixelsOf(this.painter.imageFor(layout, laying(shadows), light, configuration))).toList();
        int[] relit = pixelsOf(this.painter.imageFor(otherLight, laying(List.of(shadow)),
                SceneLight.of(otherLight.ground().light()), configuration));
        int[] back = pixelsOf(this.painter.imageFor(layout, laying(List.of(shadow)), light, configuration));

        assertThat(changed).allSatisfy(pixels -> assertThat(pixels).isNotEqualTo(first));
        assertThat(relit).isNotEqualTo(first);
        assertThat(back).isEqualTo(first);
    }

    @Test
    void aGroundLaidAnewWhereShadowsChangedMatchesOneLaidWhole() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 6, 6);
        world.towers().add(TowerFixtures.tower(TowerFactory.Type.SNIPER, world, 2, 2));
        TowerShadowDraw shadow = new BoardRenderer(world, CellHighlight::none, List::of, () -> 0).buildFrame(0, 0.0, 0.0).shadows()
                .getFirst();
        GraphicsConfiguration configuration = configurationOf(canvas(1, 1));
        GroundPainter.Layout layout = GroundPainter.Layout.of(PALE, BoardFixtures.SCALE, 192, 192).withZoom(2.5, 2.5);
        SceneLight light = SceneLight.of(PALE.light());
        List<TowerShadowDraw> row = List.of(at(shadow, 48, false), at(shadow, 80, false), at(shadow, 112, true),
                at(shadow, 144, false));
        List<TowerShadowDraw> changed = List.of(at(shadow, 48, false), at(shadow, 80, true), at(shadow, 144, false));
        this.painter.imageFor(layout, laying(row), light, configuration);

        int[] inPart = pixelsOf(this.painter.imageFor(layout, laying(changed), light, configuration));
        int[] whole = pixelsOf(new GroundPainter().imageFor(layout, laying(changed), light, configuration));

        assertThat(inPart).isEqualTo(whole);
    }

    private static GroundPainter.Laying laying(List<TowerShadowDraw> shadows) {
        return new GroundPainter.Laying(shadows, BoardMood.calm());
    }

    private static TowerShadowDraw at(TowerShadowDraw shadow, float x, boolean sanctuary) {
        return new TowerShadowDraw(shadow.tier(), x, shadow.centerY(), sanctuary);
    }
}
