package td.ui.board;

import td.cell.CellHighlight;
import td.path.PathColor;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Glows;
import td.ui.paint.GroundMarks;
import td.ui.paint.Hud;
import td.ui.paint.Stamps;
import td.ui.render.CellDraw;
import td.ui.render.CellGridDraw;
import td.ui.render.PathMarkerBrightness;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PathMarkerShape;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** Paints the marks that lie flat on the floor under the zones: the dev grid, the cell under the pointer and the path markers. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GroundMarkPainter {

    /** A placement hover: green where a tower builds, amber where the credits fall short, red where nothing builds. */
    private static final Color CELL_BUILD = new Color(0x9cff8a);
    private static final Color CELL_SHORT = new Color(0xffb44a);
    private static final Color CELL_BLOCKED_TONE = new Color(0xff6a5a);
    private static final float PLACE_GLOW_REACH = 0.6f;
    private static final float PLACE_GLOW_ALPHA = 0.3f;
    private static final float PLACE_FILL_ALPHA = 0.14f;
    private static final float PLACE_CORNER = 0.25f;
    private static final float REACH_ALPHA = 0.6f;
    private static final float BLOCKED_REACH_ALPHA = 0.35f;
    private static final Color GUIDE = new Color(255, 255, 255, 31);
    /** The HUD's own border, so the dev grid reads as part of the panel chrome. */
    private static final Color CELL_GRID_LINE = Hud.BORDER_DISABLED;
    private static final Color CELL_BLOCKED = new Color(39, 39, 40);
    private static final int PATH_MARKER_FACINGS = 64;
    /** A dash's half length and half thickness, in its marker size. */
    private static final float DASH_LENGTH = 1.9f;
    private static final float DASH_THICKNESS = 0.45f;
    /** The trail dim and the chevrons brighter, both paled toward white from the lane's colour. */
    private static final float TRAIL_ALPHA = 0.35f;
    private static final float TRAIL_PALE = 0.25f;
    private static final float CHEVRON_ALPHA = 0.75f;
    private static final float CHEVRON_PALE = 0.5f;
    /** A chevron's wake: how far behind it, in its size, and how strong against it. */
    private static final float WAKE_BEHIND = 1.3f;
    private static final float WAKE_ALPHA = 0.27f;
    /** On a boss's dark ground: how much of the way to full strength the marks come, and the light round a chevron. */
    private static final float DARK_BRIGHTENS = 0.7f;
    private static final float DARK_GLOW_REACH = 3.6f;
    private static final float DARK_GLOW_ALPHA = 0.28f;

    /** One-pixel lines on each cell's right and bottom edge only, so neighbours share one line. */
    void paintCellGrid(Graphics2D g2, CellGridDraw grid, RenderFrame frame) {
        int scale = frame.scale();
        g2.setColor(CELL_BLOCKED);
        for (CellGridDraw.BlockedCell cell : grid.blockedCells()) {
            g2.fillRect(cell.x(), cell.y(), scale - 1, scale - 1);
        }
        g2.setColor(CELL_GRID_LINE);
        for (int x = scale - 1; x <= frame.maxX(); x += scale) {
            g2.drawLine(x, 0, x, frame.maxY());
        }
        for (int y = scale - 1; y <= frame.maxY(); y += scale) {
            g2.drawLine(0, y, frame.maxX(), y);
        }
    }

    void paintCell(Graphics2D g2, CellDraw cell, RenderFrame frame) {
        // a selection lights the tower's own footing, which its ground painter does; the cell itself shows nothing
        if (cell.highlight() == CellHighlight.Kind.PLACE) {
            paintPlaceHighlight(g2, cell, frame);
        }
    }

    /**
     * Where a tower would go: guides along the cell's row and column, its footing lit green, amber or red, and its reach
     * a hairline on every cell it hovers, so a blocked cell still shows what a tower there would reach.
     */
    private static void paintPlaceHighlight(Graphics2D g2, CellDraw cell, RenderFrame frame) {
        int scale = frame.scale();
        Placing placing = Placing.of(cell);
        Color tone = toneOf(placing);
        float cx = cell.x() + scale / 2f;
        float cy = cell.y() + scale / 2f;
        paintGuides(g2, cell, frame);
        Glows.paint(g2, cx, cy, scale * PLACE_GLOW_REACH, tone, PLACE_GLOW_ALPHA);
        g2.setColor(ColorAlpha.withAlpha(tone, Math.round(255 * PLACE_FILL_ALPHA)));
        float corner = scale * PLACE_CORNER;
        g2.fill(new RoundRectangle2D.Float(cell.x(), cell.y(), scale, scale, corner, corner));
        GroundMarks.reach(g2, cx, cy, cell.rangeCells(), scale, tone,
                placing == Placing.BLOCKED ? BLOCKED_REACH_ALPHA : REACH_ALPHA);
    }

    private static Color toneOf(Placing placing) {
        return switch (placing) {
            case BUILD -> CELL_BUILD;
            case SHORT -> CELL_SHORT;
            case BLOCKED -> CELL_BLOCKED_TONE;
        };
    }

    /** Faint hairlines along the hovered cell's row and column, across the board. */
    private static void paintGuides(Graphics2D g2, CellDraw cell, RenderFrame frame) {
        int scale = frame.scale();
        Stroke stroke = g2.getStroke();
        double device = Math.max(1e-6, g2.getTransform().getScaleX());
        g2.setStroke(new BasicStroke((float) (1 / device)));
        g2.setColor(GUIDE);
        for (int side = 0; side <= 1; side++) {
            float y = cell.y() + side * scale;
            float x = cell.x() + side * scale;
            g2.draw(new Line2D.Float(0, y, frame.maxX(), y));
            g2.draw(new Line2D.Float(x, 0, x, frame.maxY()));
        }
        g2.setStroke(stroke);
    }

    /** Draws path markers alone, for a lane's colour swatch. */
    public void paintPathMarkers(Graphics2D g2, List<PathMarkerDraw> markers) {
        this.paintPathMarkers(g2, markers, 0f);
    }

    /** Draws path markers on ground {@code dark} of the way to black, which they light up against. */
    void paintPathMarkers(Graphics2D g2, List<PathMarkerDraw> markers, float dark) {
        for (PathMarkerDraw marker : markers) {
            paintPathMarker(g2, marker, dark);
        }
    }

    /**
     * A mark turns in steps, so the few pictures of each are kept rather than filled again every frame; how strong it
     * shows is the composite's. A chevron leaves a faint wake of itself behind it.
     */
    private static void paintPathMarker(Graphics2D g2, PathMarkerDraw marker, float dark) {
        int facing = Math.floorMod((int) Math.round(marker.facingRadians() / (2 * Math.PI) * PATH_MARKER_FACINGS),
                PATH_MARKER_FACINGS);
        PathColor lane = marker.color();
        Color fill = Hud.mix(new Color(lane.r(), lane.g(), lane.b()), Color.WHITE, paleOf(marker.shape()));
        PathMarkerLook look = new PathMarkerLook(marker.shape(), fill.getRGB(), marker.size(), facing);
        float bright = alphaOf(marker.brightness());
        float strength = Math.clamp(marker.strength(), 0f, 1f);
        float alpha = (bright + (1f - bright) * DARK_BRIGHTENS * dark) * strength;
        Composite composite = g2.getComposite();
        if (marker.shape() == PathMarkerShape.CHEVRON) {
            double heading = facing * 2 * Math.PI / PATH_MARKER_FACINGS;
            float back = marker.size() * WAKE_BEHIND;
            Glows.paint(g2, marker.x(), marker.y(), marker.size() * DARK_GLOW_REACH,
                    new Color(lane.r(), lane.g(), lane.b()), DARK_GLOW_ALPHA * dark * strength);
            place(g2, look, marker.x() - (float) Math.cos(heading) * back, marker.y() - (float) Math.sin(heading) * back,
                    alpha * WAKE_ALPHA);
        }
        place(g2, look, marker.x(), marker.y(), alpha);
        g2.setComposite(composite);
    }

    private static void place(Graphics2D g2, PathMarkerLook look, float x, float y, float alpha) {
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        Stamps.paint(g2, look, x, y, look.size() * 2.5, g -> {
            g.rotate(look.facing() * 2 * Math.PI / PATH_MARKER_FACINGS);
            g.setColor(new Color(look.rgb(), true));
            g.fill(markerShape(look.shape(), look.size()));
        });
    }

    private record PathMarkerLook(PathMarkerShape shape, int rgb, float size, int facing) {
    }

    /** Dim for the trail, bright for the travelling chevrons. */
    private static float alphaOf(PathMarkerBrightness brightness) {
        return switch (brightness) {
            case STATIC -> TRAIL_ALPHA;
            case MOVING -> CHEVRON_ALPHA;
        };
    }

    private static float paleOf(PathMarkerShape shape) {
        return switch (shape) {
            case DASH -> TRAIL_PALE;
            case CHEVRON -> CHEVRON_PALE;
        };
    }

    private static Shape markerShape(PathMarkerShape shape, float size) {
        return switch (shape) {
            case DASH -> new RoundRectangle2D.Float(-size * DASH_LENGTH, -size * DASH_THICKNESS, size * DASH_LENGTH * 2,
                    size * DASH_THICKNESS * 2, size * DASH_THICKNESS * 2, size * DASH_THICKNESS * 2);
            case CHEVRON -> chevron(size);
        };
    }

    /** A soft arrowhead, its tail notched shallow. */
    private static Shape chevron(float size) {
        Path2D.Float head = new Path2D.Float();
        head.moveTo(-size, -size * 1.2f);
        head.lineTo(size * 0.9f, 0);
        head.lineTo(-size, size * 1.2f);
        head.lineTo(-size * 0.4f, 0);
        head.closePath();
        return head;
    }
}
