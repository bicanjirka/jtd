package td.ui.board;

import td.path.PathColor;
import td.ui.paint.ColorAlpha;
import td.ui.paint.GlyphShapes;
import td.ui.paint.Hud;
import td.ui.paint.SoftLine;
import td.ui.paint.Stamps;
import td.ui.render.CellDraw;
import td.ui.render.CellGridDraw;
import td.ui.render.PathMarkerBrightness;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PathMarkerShape;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** Paints the marks that lie flat on the floor under the zones: the dev grid, the cell under the pointer and the path markers. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class GroundMarkPainter {

    private static final Color CELL_OK = Color.GRAY;
    private static final Color CELL_NOK = Color.RED;
    /** A free cell the credits can't build the tower on yet: amber, apart from the red of a cell nothing builds on. */
    private static final Color CELL_SHORT = new Color(255, 170, 60);
    private static final Color CELL_RANGE = new Color(250, 250, 210, 120);
    /** The HUD's own border, so the dev grid reads as part of the panel chrome. */
    private static final Color CELL_GRID_LINE = Hud.BORDER_DISABLED;
    private static final Color CELL_BLOCKED = new Color(39, 39, 40);
    private static final int PATH_MARKER_FACINGS = 64;
    /** A dash's half length and half thickness, in its marker size. */
    private static final float DASH_LENGTH = 1.9f;
    private static final float DASH_THICKNESS = 0.7f;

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
        switch (cell.highlight()) {
            case PLACE -> paintPlaceHighlight(g2, cell, frame);
            case SELECT -> paintSelectHighlight(g2, cell, frame);
            case NONE -> {
            }
        }
    }

    private static void paintPlaceHighlight(Graphics2D g2, CellDraw cell, RenderFrame frame) {
        int scale = frame.scale();
        int x = cell.x();
        int y = cell.y();
        Color highlightColor = !cell.buildable() ? CELL_NOK : cell.affordable() ? CELL_OK : CELL_SHORT;

        paintRangeCircle(g2, cell, frame);

        g2.setColor(ColorAlpha.withAlpha(highlightColor, 55));
        g2.drawLine(x, 0, x, frame.maxY());
        g2.drawLine(x + scale, 0, x + scale, frame.maxY());
        g2.drawLine(0, y, frame.maxX(), y);
        g2.drawLine(0, y + scale, frame.maxX(), y + scale);
        g2.fillRect(x, y, scale, scale);

        g2.setColor(ColorAlpha.withAlpha(highlightColor, 90));
        g2.drawRoundRect(x - scale, y - scale, scale * 3, scale * 3, 40, 40);

        g2.setColor(highlightColor);
        g2.drawRect(x, y, scale, scale);
    }

    private static void paintRangeCircle(Graphics2D g2, CellDraw cell, RenderFrame frame) {
        int scale = frame.scale();
        float realRange = cell.rangeCells() * scale;
        float halfScale = (float) scale / 2;
        SoftLine.paint(g2, new Ellipse2D.Float(cell.x() - realRange + halfScale, cell.y() - realRange + halfScale,
                realRange * 2, realRange * 2), CELL_RANGE);
    }

    private static void paintSelectHighlight(Graphics2D g2, CellDraw cell, RenderFrame frame) {
        int scale = frame.scale();
        int x = cell.x();
        int y = cell.y();
        g2.setColor(ColorAlpha.withAlpha(CELL_OK, 80));
        g2.fillRect(x, y, scale, scale);
        g2.setColor(CELL_OK);
        g2.drawRect(x - 1, y - 1, scale + 1, scale + 1);
    }

    /** Draws path markers alone, for a lane's colour swatch. */
    public void paintPathMarkers(Graphics2D g2, List<PathMarkerDraw> markers) {
        for (PathMarkerDraw marker : markers) {
            this.paintPathMarker(g2, marker);
        }
    }

    /** A mark turns in steps, so the few pictures of each are kept rather than filled again every frame. */
    void paintPathMarker(Graphics2D g2, PathMarkerDraw marker) {
        int facing = Math.floorMod((int) Math.round(marker.facingRadians() / (2 * Math.PI) * PATH_MARKER_FACINGS),
                PATH_MARKER_FACINGS);
        PathColor color = marker.color();
        Color fill = ColorAlpha.withAlpha(new Color(color.r(), color.g(), color.b()), pathMarkerAlpha(marker.brightness()));
        Stamps.paint(g2, new PathMarkerLook(marker.shape(), fill, marker.size(), facing), marker.x(), marker.y(),
                marker.size() * 1.5, g -> {
                    g.rotate(facing * 2 * Math.PI / PATH_MARKER_FACINGS);
                    g.setColor(fill);
                    g.fill(markerShape(marker.shape(), marker.size()));
                });
    }

    private record PathMarkerLook(PathMarkerShape shape, Color fill, float size, int facing) {
    }

    /** Dim for the trail, bright for the moving chevrons. */
    private static int pathMarkerAlpha(PathMarkerBrightness brightness) {
        return switch (brightness) {
            case STATIC -> 70;
            case MOVING -> 210;
        };
    }

    private static Shape markerShape(PathMarkerShape shape, float size) {
        return switch (shape) {
            case DASH -> new RoundRectangle2D.Float(-size * DASH_LENGTH, -size * DASH_THICKNESS, size * DASH_LENGTH * 2,
                    size * DASH_THICKNESS * 2, size * DASH_THICKNESS * 2, size * DASH_THICKNESS * 2);
            case CHEVRON -> GlyphShapes.chevronShape(size);
        };
    }
}
