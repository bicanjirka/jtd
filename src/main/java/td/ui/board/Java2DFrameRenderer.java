package td.ui.board;

import td.board.BoardLight;
import td.ui.enemy.EnemyPainter;
import td.ui.enemy.EnemySprites;
import td.ui.number.DamageNumberPainter;
import td.ui.paint.BodyPicturesTally;
import td.ui.paint.KeptPatches;
import td.ui.paint.KeptPictures;
import td.ui.paint.SceneLight;
import td.ui.place.PlacePainter;
import td.ui.render.BlastGroundDraw;
import td.ui.render.BoardDraw;
import td.ui.render.CellDraw;
import td.ui.render.CritSparkDraw;
import td.ui.render.DamageNumberDraw;
import td.ui.render.EdgeDraw;
import td.ui.render.EnemyDraw;
import td.ui.render.EnemyOverlayDraw;
import td.ui.render.OnZoneDraw;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PlaceDraw;
import td.ui.render.PlayerSpellDraw;
import td.ui.render.ProjectileDraw;
import td.ui.render.RenderFrame;
import td.ui.render.SceneryDraw;
import td.ui.render.TowerEffectDraw;
import td.ui.render.TowerGroundDraw;
import td.ui.render.TowerSpriteDraw;
import td.ui.render.UpgradeArrowDraw;
import td.ui.render.ZonePatchDraw;
import td.ui.tower.BlastArt;
import td.ui.tower.ProjectilePainter;
import td.ui.tower.TowerEffectPainter;
import td.ui.tower.TowerGroundPainter;
import td.ui.tower.TowerSprites;
import td.ui.tower.ZonePainter;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.util.List;
import java.util.Optional;

/**
 * Turns a {@link RenderFrame} into {@code Graphics2D} calls: the only way board content is painted. It lays the floor,
 * then paints the frame's layers in their order, handing each draw record to the painter of its family, under the
 * level's light.
 * <p>
 * {@code Panel*} components use AWT for layout and previews but never paint board content; they paint through the same
 * painters ({@link EnemyPainter}, {@code GlyphPainter}, {@link GroundMarkPainter}).
 * <p>
 * Over the board's top edge lies its {@link Headroom}: a {@code Graphics2D} with room there shows it, at the pixels above
 * the board's first.
 * <p>
 * It tells its {@link PaintClock} what it paints: what is no part of the scene stage by stage, the scene draw by draw.
 * <p>
 * It owns the pictures it keeps from frame to frame ({@link KeptPictures}), with their budgets and the allowance a
 * paint of the board spends on pictures first seen: two renderers share none of them.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class Java2DFrameRenderer {

    private final PaintClock clock;
    private final KeptPictures pictures = new KeptPictures();
    private final EnemyPainter enemies = new EnemyPainter();
    private final GroundMarkPainter groundMarks = new GroundMarkPainter();
    private final TowerEffectPainter towerEffects = new TowerEffectPainter();
    private final TowerGroundPainter towerGround = new TowerGroundPainter();
    private final ZonePainter zones = new ZonePainter(new KeptPatches());
    private final GroundPainter groundPainter = new GroundPainter(this.zones);
    private final EdgeLayer edge = new EdgeLayer();
    private SceneLight light = SceneLight.none();
    /** Empty until the first frame, so that frame's light is made whatever it is. */
    private Optional<BoardLight> lightFor = Optional.empty();
    /** What stands on the place of the frame being painted, from the first piece the scene comes to. */
    private Optional<PlacePainter.Standing> standing = Optional.empty();

    public Java2DFrameRenderer(PaintClock clock) {
        this.clock = clock;
    }

    /** Paints {@code frame} once, as a still render does: every picture it shows is painted, whatever it takes. */
    public void paint(Graphics2D g2, RenderFrame frame) {
        this.pictures.paint(() -> BoardThump.paint(g2, frame, () -> this.paintFrame(g2, frame)));
    }

    /**
     * Paints {@code frame} in a loop that paints the board frame after frame: what it shows for the first time shares one
     * allowance, and what time it leaves goes to pictures wanted soon.
     */
    public void paintBoard(Graphics2D g2, RenderFrame frame) {
        this.pictures.paintBoard(() -> BoardThump.paint(g2, frame, () -> this.paintFrame(g2, frame)));
    }

    /**
     * Whether {@code frame}, the first of a game, may be painted on {@code g2} without holding it up for its ground. Where
     * not, the ground is under way on a thread of its own: ask again a little later.
     */
    public boolean isGroundLaid(Graphics2D g2, RenderFrame frame) {
        return this.pictures.painted(() -> this.groundPainter.isLaid(layoutOf(frame), g2.getTransform(), g2.getDeviceConfiguration()));
    }

    /** What the last {@link #paintBoard} spent on pictures it had not kept yet. */
    public long firstSightNanos() {
        return this.pictures.allowance().spentNanos();
    }

    /** What it keeps of the enemies' bodies, for a report. */
    public BodyPicturesTally enemyBodiesKept() {
        return EnemySprites.tallyOf(this.pictures);
    }

    private void paintFrame(Graphics2D g2, RenderFrame frame) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        // Board art is all vector; set so this Graphics2D matches icon rendering, which needs it
        // under HiDPI scaling.
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER));
        Headroom.paint(g2, frame);
        Shape all = g2.getClip();
        g2.clip(Headroom.board(frame));
        // paint() skips super.paint(), so the ground's fill is what clears the previous frame.
        this.clock.enter(BoardStage.GROUND);
        this.light = this.lightOf(frame.ground().light());
        GroundPainter.Layout layout = layoutOf(frame);
        if (frame.plan().place().filter(PlaceDraw::begun).isPresent()) {
            this.groundPainter.leaveOtherThan(layout);
        }
        this.groundPainter.paint(g2, layout, GroundCover.of(frame), frame.dark(), this.light,
                GroundMoods.Spread.of(frame.plan().place()));
        this.standing = Optional.empty();
        if (frame.plan().place().filter(place -> !place.stage().landmarks().isEmpty()).isPresent()) {
            this.standingOn(frame).paintLight(g2);
        }
        frame.plan().place().ifPresent(place -> PlacePainter.paintLife(g2, place, boardOf(frame), frame.dark()));
        frame.plan().cracks().forEach(crack -> CrackPainter.paint(g2, crack, frame.scale()));
        frame.cellGrid().ifPresent(grid -> this.groundMarks.paintCellGrid(g2, grid, frame));
        this.clock.leave();

        this.clock.enter(BoardStage.PATH_MARKS);
        this.groundMarks.paintPathMarkers(g2, this.markersOn(frame), frame.dark().share());
        for (CellDraw cell : frame.cells()) {
            this.groundMarks.paintCell(g2, cell, frame);
        }
        this.clock.leave();

        this.clock.enter(BoardStage.ZONE_PATCHES);
        for (ZonePatchDraw patch : frame.zones()) {
            // One that lasts lies in the ground's picture.
            if (!patch.look().lasts()) {
                this.zones.paintPatch(g2, patch, frame.scale());
            }
        }
        this.clock.leave();

        if (frame.boardFlash().isPresent()) {
            this.clock.enter(BoardStage.BOARD_FLASH);
            BoardLightPainter.paintShadows(g2, frame);
            this.clock.leave();
        }

        boolean onGround = true;
        for (BoardDraw draw : frame.scene()) {
            if (onGround && !draw.liesOnGround()) {
                onGround = false;
                g2.setClip(all);
            }
            this.clock.enter(draw);
            this.paintDraw(g2, draw, frame);
            this.clock.leave();
        }
        g2.setClip(all);
        if (frame.boardFlash().isPresent()) {
            this.clock.enter(BoardStage.BOARD_FLASH);
            BoardLightPainter.paintLight(g2, frame);
            this.clock.leave();
        }
        this.zones.endFrame();
    }

    private static GroundPainter.Layout layoutOf(RenderFrame frame) {
        return GroundPainter.Layout.of(frame.ground(), frame.scale(), frame.maxX(), frame.maxY())
                .withWalls(frame.plan().walls()).withSigns(frame.plan().signs()).withStage(frame.plan().stage());
    }

    /** The markers of {@code frame} on the ground it was just painted on: those that come with a ground still spreading, as far as that lies under them. */
    private List<PathMarkerDraw> markersOn(RenderFrame frame) {
        Optional<PlacePainter.Reach> spreading = frame.plan().place().map(PlaceDraw::stage).flatMap(stage -> this.groundPainter.coming(stage)
                .map(coming -> PlacePainter.reach(stage, coming, boardOf(frame))));
        return spreading.map(ground -> frame.pathMarkers().stream().map(marker -> on(ground, marker, frame.scale())).toList()).orElseGet(frame::pathMarkers);
    }

    private static PathMarkerDraw on(PlacePainter.Reach ground, PathMarkerDraw marker, int scale) {
        return marker.comesWithGround()
                ? marker.withStrength(marker.strength() * (float) ground.share(marker.x() / scale, marker.y() / scale)) : marker;
    }

    private static PlacePainter.Board boardOf(RenderFrame frame) {
        return new PlacePainter.Board(frame.scale(), frame.maxX(), frame.maxY(), frame.dark().mood().turned());
    }

    /** What {@code edge} shows, whole on the board, and as far as it is shown over its top edge. */
    private void paintOverEdge(Graphics2D g2, EdgeDraw edge, RenderFrame frame) {
        Shape all = g2.getClip();
        g2.clip(Headroom.board(frame));
        this.paintDraw(g2, edge.draw(), frame);
        g2.setClip(all);
        if (edge.shown() > 0f) {
            this.edge.paint(g2, Headroom.strip(frame), edge.shown(), layer -> this.paintDraw(layer, edge.draw(), frame));
        }
    }

    private void paintDraw(Graphics2D g2, BoardDraw draw, RenderFrame frame) {
        int scale = frame.scale();
        switch (draw) {
            case TowerGroundDraw ground -> this.towerGround.paintTowerGround(g2, ground, scale, this.light);
            case BlastGroundDraw ground -> BlastArt.ground(g2, ground);
            case OnZoneDraw zone -> this.zones.paint(g2, zone, scale, this.light);
            case EnemyDraw enemy -> this.enemies.paintEnemy(g2, enemy, this.light);
            case EnemyOverlayDraw overlay -> this.enemies.paintOverlay(g2, overlay, scale, this.light);
            case CritSparkDraw spark -> this.enemies.paintCritSpark(g2, spark);
            case TowerSpriteDraw sprite -> TowerSprites.paint(g2, sprite, scale, this.light);
            case UpgradeArrowDraw arrow -> this.towerGround.paintUpgradeArrow(g2, arrow.sprite(), scale);
            case TowerEffectDraw effect -> this.towerEffects.paint(g2, effect, scale, this.light);
            case ProjectileDraw projectile -> ProjectilePainter.paint(g2, projectile, scale);
            case DamageNumberDraw number -> DamageNumberPainter.paint(g2, number, scale);
            case EdgeDraw edged -> this.paintOverEdge(g2, edged, frame);
            case PlayerSpellDraw spell -> PlayerSpellPainter.paint(g2, spell, scale, this.light);
            case SceneryDraw piece -> this.standingOn(frame).paint(g2, piece);
        }
    }

    /** What stands on {@code frame}'s place: looked up once in a paint, however many pieces stand, and once its ground is painted. */
    private PlacePainter.Standing standingOn(RenderFrame frame) {
        if (this.standing.isEmpty()) {
            this.standing = frame.plan().place().map(place -> PlacePainter.standing(
                    new PlacePainter.Seen(place, this.groundPainter.dark(), this.groundPainter.coming(place.stage())),
                    boardOf(frame)));
        }
        return this.standing.orElseThrow(() -> new IllegalStateException("A piece stands in a frame that has no place"));
    }

    /** The frame's light, the same object while the level's light stays, so kept pictures find their key fast. */
    private SceneLight lightOf(BoardLight board) {
        return this.lightFor.filter(board::equals).map(_ -> this.light).orElseGet(() -> this.keepLight(board));
    }

    private SceneLight keepLight(BoardLight board) {
        this.lightFor = Optional.of(board);
        return SceneLight.of(board);
    }
}
