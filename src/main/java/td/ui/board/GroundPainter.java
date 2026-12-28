package td.ui.board;

import td.board.BoardGround;
import td.ui.paint.ColorAlpha;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.place.PlacePainter;
import td.ui.render.BoardDark;
import td.ui.render.GroundSignDraw;
import td.ui.render.PlaceStage;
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
 * Paints a board's floor with its motif ({@link GroundMotifs}) or the relief of its place, its walls and its air, under everything else on the board,
 * and keeps it as a picture.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GroundPainter {

    private final ZonePainter zones;
    private final GroundMoods moods;
    private Optional<Painted> painted = Optional.empty();
    /** The next stage of its place, while it is laid. */
    private Optional<ComingGround> coming = Optional.empty();
    /** A ground asked for ahead of its first paint, until it is taken or that paint comes. */
    private Optional<GroundCut> cut = Optional.empty();

    /** The fields on the ground are painted by {@code zones}. */
    GroundPainter(ZonePainter zones) {
        this.zones = zones;
        this.moods = new GroundMoods(zones);
    }

    /**
     * Everything the image of a ground depends on.
     *
     * @param stage what the relief of the place it lies in is cut from, for a ground that has one
     */
    record Layout(BoardGround ground, int scale, int width, int height, double zoomX, double zoomY, WallPlan walls,
                  List<GroundSignDraw> signs, Optional<PlaceStage> stage) {

        /** A board of {@code width} by {@code height} pixels, unzoomed, with no walls, no sign and no place. */
        static Layout of(BoardGround ground, int scale, int width, int height) {
            return new Layout(ground, scale, width, height, 1, 1, WallPlan.none(), List.of(), Optional.empty());
        }

        Layout withZoom(double x, double y) {
            return new Layout(this.ground, this.scale, this.width, this.height, x, y, this.walls, this.signs, this.stage);
        }

        Layout withWalls(WallPlan walls) {
            return new Layout(this.ground, this.scale, this.width, this.height, this.zoomX, this.zoomY, walls, this.signs, this.stage);
        }

        Layout withSigns(List<GroundSignDraw> signs) {
            return new Layout(this.ground, this.scale, this.width, this.height, this.zoomX, this.zoomY, this.walls, signs, this.stage);
        }

        Layout withStage(Optional<PlaceStage> stage) {
            return new Layout(this.ground, this.scale, this.width, this.height, this.zoomX, this.zoomY, this.walls, this.signs, stage);
        }

        /** Whether it is {@code before} with its place in a later stage or other marks of the level's sign. */
        boolean isLaterStageOf(Layout before) {
            return this.stage.isPresent() && before.stage.isPresent() && this.stage.get().follows(before.stage.get()) && !this.equals(before)
                    && this.withStage(before.stage).withSigns(before.signs).equals(before);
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
     * every frame, so they are drawn once into an image the size of the board on screen, which lands on whole pixels. A
     * place's next stage spreads over the one before it as {@code spread} says.
     */
    void paint(Graphics2D g2, Layout board, GroundCover cover, BoardDark dark, SceneLight light, GroundMoods.Spread spread) {
        AffineTransform view = g2.getTransform();
        Layout layout = board.withZoom(view.getScaleX(), view.getScaleY());
        GraphicsConfiguration configuration = g2.getDeviceConfiguration();
        g2.setTransform(AffineTransform.getTranslateInstance(Math.round(view.getTranslateX()),
                Math.round(view.getTranslateY())));
        boolean waits = !dark.isSettled() || this.moods.isSpreading() || spread.isAwaited();
        this.moods.paint(g2, new GroundMoods.Scene(this.bare(layout, configuration, waits), cover, light, configuration), dark, spread);
        g2.setTransform(view);
        for (ZonePatchDraw field : cover.fields()) {
            this.zones.keepPatch(field, layout.scale(), layout.zoomX());
        }
    }

    /**
     * What of the place's stage before {@code asked} still shows in the ground it last painted: all of it while the
     * ground of {@code asked} is laid, then less as that spreads. Empty once the ground is all of {@code asked}: what
     * stands on a place changes with its ground, so it reads this.
     */
    Optional<PlacePainter.Coming> coming(PlaceStage asked) {
        Optional<PlaceStage> shown = this.painted.flatMap(kept -> kept.layout().stage());
        if (shown.filter(before -> !before.equals(asked)).isPresent()) {
            return shown.map(before -> new PlacePainter.Coming(before, 0));
        }
        return this.moods.coming();
    }

    /** The dark it last painted the ground in ({@link GroundMoods#dark}). */
    BoardDark dark() {
        return this.moods.dark();
    }

    /**
     * Whether {@code board}'s ground, seen through {@code view}, may be painted without being cut in that paint: until then it
     * is cut on a thread of its own, one at a time, so that the one asked for last is the one that is taken. A cut that
     * failed is left to the paint.
     */
    boolean isLaid(Layout board, AffineTransform view, GraphicsConfiguration configuration) {
        Layout layout = board.withZoom(view.getScaleX(), view.getScaleY());
        if (this.isPainted(layout)) {
            return true;
        }
        if (this.cut.filter(begun -> !begun.isOver()).isPresent()) {
            return false;
        }
        if (this.endCut(layout)) {
            return true;
        }
        this.cut = Optional.of(GroundCut.begin(layout, configuration));
        return false;
    }

    /** Lets go of the ground asked for ahead, and takes it if it is {@code layout}'s; whether that one's cut is over. */
    private boolean endCut(Layout layout) {
        Optional<GroundCut> over = this.cut.filter(begun -> begun.isOver() && begun.isOf(layout));
        this.cut = Optional.empty();
        over.flatMap(GroundCut::made).ifPresent(this::take);
        return over.isPresent();
    }

    /** {@code made} is the ground from now on, that of a game that has only begun: nothing leads to it from the one before. */
    private void take(GroundCut.Made made) {
        this.painted = Optional.of(made.ground());
        this.coming = Optional.empty();
        this.moods.forget();
        made.place().ifPresent(PlacePainter::take);
    }

    private boolean isPainted(Layout layout) {
        return this.painted.filter(kept -> kept.layout().equals(layout)).isPresent();
    }

    /** Forgets the ground of the game before one that has only begun, unless it was {@code board} unzoomed: no stage of it leads to this one. */
    void leaveOtherThan(Layout board) {
        if (this.painted.filter(kept -> kept.layout().withZoom(1, 1).equals(board)).isEmpty()) {
            this.painted = Optional.empty();
            this.coming = Optional.empty();
            this.moods.forget();
        }
    }

    /**
     * The bare ground of {@code layout}: the one it already has, unless the layout changed. A place's next stage is laid over
     * some paints, and the ground before it is given until then, and for as long as it {@code waits}: while the ground sweeps from one mood or stage to another.
     */
    private Painted bare(Layout layout, GraphicsConfiguration configuration, boolean waits) {
        if (this.cut.isPresent()) {
            // One still running is not waited for: only an entrance ended early, by a click or a resize, leaves one, and
            // with the code run in, cutting again holds up a few frames at most.
            this.endCut(layout);
        }
        Optional<Painted> before = this.painted.filter(kept -> layout.isLaterStageOf(kept.layout()));
        if (before.isPresent() && KeptPictures.current().allowance().isOpen()) {
            if (!waits && this.layOn(layout, configuration)) {
                this.painted = this.coming.map(ComingGround::whole);
                this.coming = Optional.empty();
            }
        } else if (!this.isPainted(layout)) {
            this.painted = Optional.of(painted(layout, configuration));
            this.coming = Optional.empty();
        }
        return this.painted.orElseThrow();
    }

    /** Lays a little more of the ground that comes; whether it is whole. */
    private boolean layOn(Layout layout, GraphicsConfiguration configuration) {
        ComingGround next = this.coming.filter(begun -> begun.isOf(layout)).orElseGet(() -> new ComingGround(layout, configuration));
        this.coming = Optional.of(next);
        return next.layOn();
    }

    /** The bare ground of {@code layout}, cut and painted here and now. */
    static Painted painted(Layout layout, GraphicsConfiguration configuration) {
        BufferedImage image = configuration.createCompatibleImage(layout.imageWidth(), layout.imageHeight());
        Graphics2D g2 = image.createGraphics();
        try {
            paintBare(g2, layout);
        } finally {
            g2.dispose();
        }
        return new Painted(layout, image);
    }

    /** The bare ground of {@code layout}; {@code g2} draws in the pixels of its picture. */
    static void paintBare(Graphics2D g2, Layout layout) {
        g2.scale(layout.zoomX(), layout.zoomY());
        paintGround(g2, layout);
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

    /**
     * What lies on the floor: a place's relief, {@code turned} over or not, or a motif. Between walls the floor is bare: a
     * motif lies only on the cells they run round.
     */
    static void paintMotif(Graphics2D g2, Layout layout, boolean turned) {
        Shape clip = g2.getClip();
        if (!layout.walls().isNone()) {
            Path2D.Double free = new Path2D.Double();
            int scale = layout.scale();
            layout.walls().free().forEach(cell -> free.append(new Rectangle(cell.x() * scale, cell.y() * scale, scale, scale), false));
            g2.clip(free);
        }
        GroundMotifs.paint(g2, layout.ground(), layout.scale(), layout.width(), layout.height());
        g2.setClip(clip);
        layout.stage().ifPresent(stage -> PlacePainter.paintRelief(g2, stage,
                new PlacePainter.Board(layout.scale(), layout.width(), layout.height(), turned)));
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

    /** {@code layout}'s ground with its relief turned over. */
    static void paintTurnedOver(Graphics2D g2, Layout layout) {
        paintGround(g2, layout, true);
    }
}
