package td.ui.board;

import td.board.BoardGround;
import td.ui.paint.ColorAlpha;
import td.ui.paint.SceneLight;
import td.ui.render.BoardDark;
import td.ui.render.GroundSignDraw;
import td.ui.render.WallPlan;
import td.ui.render.ZonePatchDraw;
import td.ui.tower.ZonePainter;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Optional;

/**
 * Paints a board's floor with its motif ({@link GroundMotifs}), its walls and its air, under everything else on the board,
 * and keeps it as a picture.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GroundPainter {

    private final ZonePainter zones;
    private final GroundMoods moods;
    private Optional<Painted> painted = Optional.empty();

    /** The fields on the ground are painted by {@code zones}. */
    GroundPainter(ZonePainter zones) {
        this.zones = zones;
        this.moods = new GroundMoods(zones);
    }

    /** Everything the image of a ground depends on. */
    record Layout(BoardGround ground, int scale, int width, int height, double zoomX, double zoomY, WallPlan walls,
                  List<GroundSignDraw> signs) {

        /** A board of {@code width} by {@code height} pixels, unzoomed, with no walls and no sign. */
        static Layout of(BoardGround ground, int scale, int width, int height) {
            return new Layout(ground, scale, width, height, 1, 1, WallPlan.none(), List.of());
        }

        Layout withZoom(double x, double y) {
            return new Layout(this.ground, this.scale, this.width, this.height, x, y, this.walls, this.signs);
        }

        Layout withWalls(WallPlan walls) {
            return new Layout(this.ground, this.scale, this.width, this.height, this.zoomX, this.zoomY, walls, this.signs);
        }

        Layout withSigns(List<GroundSignDraw> signs) {
            return new Layout(this.ground, this.scale, this.width, this.height, this.zoomX, this.zoomY, this.walls, signs);
        }

        Layout withGround(BoardGround ground) {
            return new Layout(ground, this.scale, this.width, this.height, this.zoomX, this.zoomY, this.walls, this.signs);
        }

        int imageWidth() {
            return Math.max(1, (int) Math.ceil(this.width * this.zoomX));
        }

        int imageHeight() {
            return Math.max(1, (int) Math.ceil(this.height * this.zoomY));
        }
    }

    /** The bare ground of {@code layout}. */
    record Painted(Layout layout, BufferedImage image) {
    }

    /**
     * Fills the whole board, so it is also what clears the previous frame. A motif is too many marks to draw again for
     * every frame, so they are drawn once into an image the size of the board on screen, which lands on whole pixels.
     */
    void paint(Graphics2D g2, Layout board, GroundCover cover, BoardDark dark, SceneLight light) {
        AffineTransform view = g2.getTransform();
        Layout layout = board.withZoom(view.getScaleX(), view.getScaleY());
        GraphicsConfiguration configuration = g2.getDeviceConfiguration();
        g2.setTransform(AffineTransform.getTranslateInstance(Math.round(view.getTranslateX()),
                Math.round(view.getTranslateY())));
        this.moods.paint(g2, new GroundMoods.Scene(this.bare(layout, configuration), cover, light, configuration), dark);
        g2.setTransform(view);
        for (ZonePatchDraw field : cover.fields()) {
            this.zones.keepPatch(field, layout.scale(), layout.zoomX());
        }
    }

    /** The bare ground of {@code layout}: the one it already has, unless the layout changed. */
    private Painted bare(Layout layout, GraphicsConfiguration configuration) {
        Painted kept = this.painted.filter(painted -> painted.layout().equals(layout))
                .orElseGet(() -> new Painted(layout, render(layout, configuration)));
        this.painted = Optional.of(kept);
        return kept;
    }

    private static BufferedImage render(Layout layout, GraphicsConfiguration configuration) {
        BufferedImage image = configuration.createCompatibleImage(layout.imageWidth(), layout.imageHeight());
        Graphics2D g2 = image.createGraphics();
        try {
            g2.scale(layout.zoomX(), layout.zoomY());
            paintGround(g2, layout);
        } finally {
            g2.dispose();
        }
        return image;
    }

    public static void paintGround(Graphics2D g2, BoardGround ground, int scale, int width, int height) {
        paintGround(g2, Layout.of(ground, scale, width, height));
    }

    private static void paintGround(Graphics2D g2, Layout layout) {
        paintGround(g2, layout, false);
    }

    private static void paintGround(Graphics2D g2, Layout layout, boolean turned) {
        g2.setColor(new Color(layout.ground().floorRgb()));
        g2.fillRect(0, 0, layout.width(), layout.height());
        paintMotif(g2, layout, turned);
        GroundSignPainter.paint(g2, layout.signs(), layout.ground(), layout.scale());
        WallPainter.paint(g2, layout);
        paintHaze(g2, layout.ground(), layout.width(), layout.height());
    }

    /** Between walls the floor is bare: the motif, {@code turned} over or not, lies only on the cells they run round. */
    static void paintMotif(Graphics2D g2, Layout layout, boolean turned) {
        Shape clip = g2.getClip();
        if (!layout.walls().isNone()) {
            Path2D.Double free = new Path2D.Double();
            int scale = layout.scale();
            layout.walls().free().forEach(cell -> free.append(new Rectangle(cell.x() * scale, cell.y() * scale, scale, scale), false));
            g2.clip(free);
        }
        GroundMotifs.paint(g2, layout.ground(), turned, layout.scale(), layout.width(), layout.height());
        g2.setClip(clip);
    }

    /**
     * The air of the level over the floor and its motif, thickest at the far (north) edge and gone at the near one, so
     * the board reads as a place that recedes. What stands on the board is painted over it, clear.
     */
    private static void paintHaze(Graphics2D g2, BoardGround ground, int width, int height) {
        if (ground.haze() <= 0f) {
            return;
        }
        Color air = new Color(ground.light().hazeRgb());
        g2.setPaint(new GradientPaint(0, 0, ColorAlpha.faded(air, ground.haze()), 0, height, ColorAlpha.faded(air, 0)));
        g2.fillRect(0, 0, width, height);
    }

    /** {@code layout}'s floor, its motif and its air, with no walls on it. */
    static void paintUnwalled(Graphics2D g2, Layout layout) {
        paintGround(g2, layout.withWalls(WallPlan.none()));
    }

    /** {@code layout}'s ground with its motif turned over. */
    static void paintTurnedOver(Graphics2D g2, Layout layout) {
        paintGround(g2, layout, true);
    }

    /** {@code layout}'s floor, its walls and its air, with no motif on it. */
    static void paintWashed(Graphics2D g2, Layout layout) {
        paintGround(g2, layout.withGround(layout.ground().withoutMotif()));
    }
}
