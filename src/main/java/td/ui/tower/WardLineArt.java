package td.ui.tower;

import td.ui.paint.KeptPictures;
import td.ui.paint.MarkerLooks;
import td.ui.render.MarkerLook;
import td.ui.render.WardOutlineDraw;
import td.ui.render.ZoneArcDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The Hush's rune line in Silence's colour, round every warded field at once: a quiet hairline with small flat runes
 * along it.
 * <p>
 * The wards stand from frame to frame, so the line is one kept picture, seen as tiles: only those the line crosses are
 * placed, since it runs round most of a full board and leaves nearly all of it clear, and when a jam or a sale changes a
 * ward, only those whose stretch of line changed are drawn again.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class WardLineArt {

    private static final float WARD_STROKE_CELLS = 0.025f;
    private static final float WARD_LINE_ALPHA = 0.5f;
    private static final float WARD_RUNE_APART_CELLS = 1.6f;
    private static final float WARD_RUNE_CELLS = 0.05f;
    private static final float WARD_RUNE_ALPHA = 0.7f;
    /** In device pixels. */
    private static final int TILE = 32;
    /** The line is followed in steps of this many device pixels to find the tiles it crosses. */
    private static final double STEP = TILE / 4.0;

    private static final KeptPictures.Part<WardLineArt> KEPT = KeptPictures.Part.of(_ -> new WardLineArt());

    private Optional<Seen> shown = Optional.empty();
    /** The stretches of line that reach each tile the line crosses. */
    private Map<Tile, List<ZoneArcDraw>> crossed = Map.of();
    private BufferedImage picture = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB_PRE);
    /** The tiles the picture holds: its corner's column and row, and how many across and down. */
    private Rectangle held = new Rectangle();
    /** The crossed tiles in device pixels from the board's corner, those side by side as one. */
    private List<Rectangle> runs = List.of();

    private WardLineArt() {
    }

    private record Seen(WardOutlineDraw ward, double zoom) {

        boolean isAkin(Seen other) {
            return this.zoom == other.zoom && this.ward.unit() == other.ward.unit();
        }
    }

    private record Tile(int column, int row) {
    }

    static void paint(Graphics2D g2, WardOutlineDraw ward) {
        if (!KeptPictures.plain(g2.getTransform())) {
            runeLine(g2, ZoneOutlineTracer.trace(ward.wards()), ward.unit());
            return;
        }
        KeptPictures kept = KeptPictures.current();
        kept.part(KEPT).place(g2, kept, ward);
    }

    private void place(Graphics2D g2, KeptPictures kept, WardOutlineDraw ward) {
        AffineTransform board = g2.getTransform();
        Seen seen = new Seen(ward, board.getScaleX());
        if (this.shown.filter(seen::equals).isEmpty()) {
            long start = System.nanoTime();
            this.draw(seen);
            kept.allowance().spend(System.nanoTime() - start);
        }
        g2.setTransform(AffineTransform.getTranslateInstance(Math.round(board.getTranslateX()), Math.round(board.getTranslateY())));
        int left = this.held.x * TILE;
        int top = this.held.y * TILE;
        for (Rectangle run : this.runs) {
            g2.drawImage(this.picture, run.x, run.y, run.x + run.width, run.y + run.height, run.x - left, run.y - top,
                    run.x - left + run.width, run.y - top + run.height, null);
        }
        g2.setTransform(board);
    }

    /** Makes the picture {@code seen}'s, drawing only the tiles that differ from what it shows. */
    private void draw(Seen seen) {
        Map<Tile, List<ZoneArcDraw>> now = crossedBy(ZoneOutlineTracer.trace(seen.ward().wards()), seen);
        boolean akin = this.shown.filter(seen::isAkin).isPresent();
        Rectangle needed = now.keySet().stream().map(tile -> new Rectangle(tile.column(), tile.row(), 1, 1))
                .reduce(Rectangle::union).orElseGet(Rectangle::new);
        if (!akin || !this.held.contains(needed)) {
            this.held = akin ? this.held.union(needed) : needed;
            this.picture = new BufferedImage(Math.max(1, this.held.width * TILE), Math.max(1, this.held.height * TILE),
                    BufferedImage.TYPE_INT_ARGB_PRE);
            this.crossed = Map.of();
        }
        this.redraw(now, seen);
        this.crossed = now;
        this.runs = this.runsOf(now.keySet());
        this.shown = Optional.of(seen);
    }

    private void redraw(Map<Tile, List<ZoneArcDraw>> now, Seen seen) {
        Set<Tile> tiles = new HashSet<>(this.crossed.keySet());
        tiles.addAll(now.keySet());
        Path2D.Double stale = new Path2D.Double();
        Set<ZoneArcDraw> lines = new LinkedHashSet<>();
        for (Tile tile : tiles) {
            List<ZoneArcDraw> line = now.getOrDefault(tile, List.of());
            if (!line.equals(this.crossed.getOrDefault(tile, List.of()))) {
                stale.append(new Rectangle((tile.column() - this.held.x) * TILE, (tile.row() - this.held.y) * TILE, TILE, TILE), false);
                lines.addAll(line);
            }
        }
        Graphics2D g = this.picture.createGraphics();
        g.clip(stale);
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, this.picture.getWidth(), this.picture.getHeight());
        g.setComposite(AlphaComposite.SrcOver);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(-this.held.x * TILE, -this.held.y * TILE);
        g.scale(seen.zoom(), seen.zoom());
        runeLine(g, lines, seen.ward().unit());
        g.dispose();
    }

    /** The tiles the line along {@code arcs} touches, each with the arcs that reach it. */
    private static Map<Tile, List<ZoneArcDraw>> crossedBy(List<ZoneArcDraw> arcs, Seen seen) {
        double zoom = seen.zoom();
        double reach = Math.max(WARD_STROKE_CELLS / 2, WARD_RUNE_CELLS) * seen.ward().unit() * zoom + STEP / 2 + 2;
        Map<Tile, List<ZoneArcDraw>> crossed = new HashMap<>();
        for (ZoneArcDraw arc : arcs) {
            int steps = Math.max(1, (int) Math.ceil(Math.abs(arc.sweepRadians()) * arc.radius() * zoom / STEP));
            for (int i = 0; i <= steps; i++) {
                double angle = arc.startRadians() + arc.sweepRadians() * i / steps;
                double x = (arc.centerX() + Math.cos(angle) * arc.radius()) * zoom;
                double y = (arc.centerY() + Math.sin(angle) * arc.radius()) * zoom;
                for (int row = tileAt(y - reach); row <= tileAt(y + reach); row++) {
                    for (int column = tileAt(x - reach); column <= tileAt(x + reach); column++) {
                        List<ZoneArcDraw> line = crossed.computeIfAbsent(new Tile(column, row), _ -> new ArrayList<>());
                        if (line.isEmpty() || line.getLast() != arc) {
                            line.add(arc);
                        }
                    }
                }
            }
        }
        return crossed;
    }

    private static int tileAt(double devicePixel) {
        return (int) Math.floor(devicePixel / TILE);
    }

    private List<Rectangle> runsOf(Set<Tile> tiles) {
        List<Rectangle> found = new ArrayList<>();
        for (int row = this.held.y; row < this.held.y + this.held.height; row++) {
            int from = this.held.x;
            for (int column = this.held.x; column <= this.held.x + this.held.width; column++) {
                if (!tiles.contains(new Tile(column, row))) {
                    if (from < column) {
                        found.add(new Rectangle(from * TILE, row * TILE, (column - from) * TILE, TILE));
                    }
                    from = column + 1;
                }
            }
        }
        return List.copyOf(found);
    }

    /** The rune line along {@code arcs}, the stretches of the wards' rims that no other ward covers. */
    private static void runeLine(Graphics2D g2, Collection<ZoneArcDraw> arcs, float unit) {
        Color silence = MarkerLooks.color(MarkerLook.SILENCED);
        Path2D edge = new Path2D.Float(Path2D.WIND_NON_ZERO);
        for (ZoneArcDraw arc : arcs) {
            float r = arc.radius();
            edge.append(new Arc2D.Float(arc.centerX() - r, arc.centerY() - r, r * 2, r * 2,
                    (float) -Math.toDegrees(arc.startRadians()), (float) -Math.toDegrees(arc.sweepRadians()), Arc2D.OPEN), false);
        }
        g2.setStroke(new BasicStroke(Math.max(1f, WARD_STROKE_CELLS * unit), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g2.setColor(TowerLifeArt.faded(silence, WARD_LINE_ALPHA));
        g2.draw(edge);
        float apart = WARD_RUNE_APART_CELLS * unit;
        for (ZoneArcDraw arc : arcs) {
            int runes = (int) (Math.abs(arc.sweepRadians()) * arc.radius() / apart);
            for (int i = 0; i < runes; i++) {
                double angle = arc.startRadians() + arc.sweepRadians() * (i + 0.5) / runes;
                rune(g2, arc.centerX() + Math.cos(angle) * arc.radius(), arc.centerY() + Math.sin(angle) * arc.radius(),
                        WARD_RUNE_CELLS * unit, TowerLifeArt.faded(silence, WARD_RUNE_ALPHA));
            }
        }
    }

    /** A small flat rune on the line: a diamond {@code r} from its middle to each point. */
    private static void rune(Graphics2D g2, double x, double y, float r, Color color) {
        Path2D.Float d = new Path2D.Float();
        d.moveTo(x, y - r);
        d.lineTo(x + r * 0.7, y);
        d.lineTo(x, y + r);
        d.lineTo(x - r * 0.7, y);
        d.closePath();
        g2.setColor(color);
        g2.fill(d);
    }
}
