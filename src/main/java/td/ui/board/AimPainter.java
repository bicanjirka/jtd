package td.ui.board;

import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.MarkerLooks;
import td.ui.paint.Stamps;
import td.ui.render.AimDraw;
import td.ui.render.AimGroundDraw;
import td.ui.render.AimSignDraw;
import td.ui.render.MarkerLook;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Paints the spell in the player's hand: what it would reach lies flat on the ground as hairlines over a faint halo, in
 * the hand's pale ink, never as a field, so it is told from what already acts. Where a cast would land nothing, the same
 * marks are broken and red, as a blocked placement is; the signs over them cross where it was aimed.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimPainter {

    /** The hand's ink, and the blocked placement's where a cast would land nothing. */
    static final Color INK = MarkerLooks.color(MarkerLook.AIM);
    static final Color BLOCKED = MarkerLooks.color(MarkerLook.BLOCKED);
    /** In shares of a cell: a hairline, the halo under it, and the least of each in device pixels. */
    private static final float HAIRLINE = 0.022f;
    private static final float HALO = 0.075f;
    private static final float HAIRLINE_LEAST = 1.1f;
    private static final float HALO_LEAST = 2.6f;
    private static final float LINE_ALPHA = 0.9f;
    private static final float HALO_ALPHA = 0.16f;
    /** A reach's inner band: how far in from its ring it fades, and how strong it is at the ring. */
    private static final float BAND_WIDTH = 0.32f;
    private static final float BAND_ALPHA = 0.1f;
    private static final int BAND_STEPS = 5;
    /** A reach's four ticks, pointing in from its ring, and a ring's radius steps a cell. */
    private static final float TICK_LENGTH = 0.3f;
    private static final int STEPS_PER_CELL = 128;
    /** A broken line's dash and gap, in cells. */
    private static final float DASH = 0.2f;
    private static final float GAP = 0.13f;
    /** A landing's ring where many lie together, a Nuke's second ring inside it, and the snap's fainter ring. */
    private static final float LANDING_RING_ALPHA = 0.7f;
    private static final float NUKE_RING_IN = 0.16f;
    private static final float SNAP_ALPHA = 0.6f;
    /**
     * The snap's ring is dotted, so it is told from a reach's whole ring and a blocked one's dashes: a dot as wide again
     * as a hairline, and the gap between two in cells.
     */
    private static final float SNAP_DOT = 2.2f;
    private static final float SNAP_GAP = 0.16f;
    /** The flight a strike falls along: how far past its first and last landing it runs, and its head. */
    private static final float FLIGHT_OVERRUN = 0.6f;
    private static final float FLIGHT_HEAD = 0.22f;
    private static final float HEAD_SPREAD = 0.7f;
    private static final float HEAD_STEP = 3f;
    private static final float FLIGHT_ALPHA = 0.55f;
    /** A stretch of a lane: how strong its field is, lit for where an enemy must be, faint for a waiting crowd. */
    private static final float TRAIL_LIT_ALPHA = 0.16f;
    private static final float TRAIL_CROWD_ALPHA = 0.07f;
    /** The bar across a lane where a stone stops it: how far it reaches past the stretch's edge, how thick. */
    private static final float BAR_OVERHANG = 0.3f;
    private static final float BAR_THICK = 0.09f;
    /** A cell's corner and its faint field. */
    private static final float CELL_CORNER = 0.25f;
    private static final float CELL_ALPHA = 0.1f;

    /** A ring on the ground as it is kept: what it stands for, whole or broken, its radius in steps, the zoom. */
    private record RingLook(AimDraw.RingRole role, boolean valid, int radiusSteps, int scale) {
    }

    /** The strokes every line of one paint shares: a hairline and its halo, whole and broken. */
    private record Pen(BasicStroke halo, BasicStroke hair, BasicStroke brokenHalo, BasicStroke brokenHair) {

        static Pen of(Graphics2D g2, int scale) {
            double device = device(g2);
            float halo = (float) Math.max(HALO_LEAST / device, scale * HALO);
            float hair = (float) Math.max(HAIRLINE_LEAST / device, scale * HAIRLINE);
            float[] dash = {scale * DASH, scale * GAP};
            return new Pen(new BasicStroke(halo, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND),
                    new BasicStroke(hair, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND),
                    new BasicStroke(halo, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, dash, 0f),
                    new BasicStroke(hair, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, dash, 0f));
        }

        /** {@code shape}'s outline as a hairline over a faint halo, broken where {@code whole} is false. */
        void line(Graphics2D g2, Shape shape, Color ink, boolean whole, float alpha) {
            g2.setStroke(whole ? this.halo : this.brokenHalo);
            g2.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * alpha * HALO_ALPHA)));
            g2.draw(shape);
            g2.setStroke(whole ? this.hair : this.brokenHair);
            g2.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * alpha * LINE_ALPHA)));
            g2.draw(shape);
        }
    }

    private AimPainter() {
    }

    static void paint(Graphics2D g2, AimDraw aim, int scale) {
        switch (aim) {
            case AimGroundDraw ground -> paintGround(g2, ground, scale);
            case AimSignDraw sign -> AimSignArt.paint(g2, sign, scale);
        }
    }

    static Color inkOf(boolean valid) {
        return valid ? INK : BLOCKED;
    }

    private static void paintGround(Graphics2D g2, AimGroundDraw ground, int scale) {
        Stroke kept = g2.getStroke();
        boolean valid = ground.valid();
        Color ink = inkOf(valid);
        Pen pen = Pen.of(g2, scale);
        List<AimDraw.Ring> landings = new ArrayList<>();
        for (AimDraw.Ring ring : ground.rings()) {
            paintRing(g2, ring, valid, scale);
            if (ring.role().landsShell()) {
                landings.add(ring);
            }
        }
        if (landings.size() > 1) {
            paintFall(g2, pen, landings.getFirst(), landings.getLast(), ink, valid, scale);
        }
        for (AimDraw.Band lane : ground.lanes()) {
            paintFlight(g2, pen, lane, ink, valid, scale);
        }
        for (AimDraw.Trail trail : ground.trails()) {
            paintTrail(g2, pen, trail, ink, valid, scale);
        }
        for (AimDraw.Square cell : ground.cells()) {
            paintCell(g2, pen, cell, ink, valid);
        }
        g2.setStroke(kept);
    }

    /**
     * A ring on the ground, kept as a picture by its radius in steps, since an aim may stand still for a whole boss's
     * turn: a reach, a snap, a landing's blast.
     */
    private static void paintRing(Graphics2D g2, AimDraw.Ring ring, boolean valid, int scale) {
        int steps = Math.max(1, Math.round(ring.radius() / scale * STEPS_PER_CELL));
        float radius = (float) steps / STEPS_PER_CELL * scale;
        float inner = switch (ring.role()) {
            case REACH -> valid ? scale * BAND_WIDTH : 0f;
            case NUKE -> scale * NUKE_RING_IN;
            case SNAP, LANDING, CALLED -> 0f;
        };
        Stamps.paintRing(g2, new RingLook(ring.role(), valid, steps, scale), ring.x(), ring.y(),
                Math.max(0, radius - inner - scale * HALO), radius + scale * HALO,
                g -> drawRing(g, ring.role(), valid, radius, scale));
    }

    private static void drawRing(Graphics2D g, AimDraw.RingRole role, boolean valid, float radius, int scale) {
        Pen pen = Pen.of(g, scale);
        Color ink = inkOf(valid);
        switch (role) {
            case REACH -> {
                if (valid) {
                    drawReach(g, pen, radius, scale);
                } else {
                    pen.line(g, circle(0, 0, radius), ink, false, 1f);
                }
            }
            case SNAP -> {
                float dot = pen.hair().getLineWidth() * SNAP_DOT;
                g.setStroke(new BasicStroke(dot, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                        new float[] {0f, scale * SNAP_GAP}, 0f));
                g.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * SNAP_ALPHA)));
                g.draw(circle(0, 0, radius));
            }
            case LANDING, CALLED -> pen.line(g, circle(0, 0, radius), ink, valid, LANDING_RING_ALPHA);
            case NUKE -> {
                pen.line(g, circle(0, 0, radius), ink, valid, LANDING_RING_ALPHA);
                pen.line(g, circle(0, 0, radius - scale * NUKE_RING_IN), ink, valid, LANDING_RING_ALPHA);
            }
        }
    }

    /**
     * All a spell reaches: a ring at its true radius, a band inside it that fades toward the middle, and four ticks in
     * from it, a sight's; the middle is left clear, so the enemies in it are seen and it reads as no field.
     */
    private static void drawReach(Graphics2D g, Pen pen, float radius, int scale) {
        float band = Math.min(radius, scale * BAND_WIDTH);
        for (int i = 0; i < BAND_STEPS; i++) {
            float width = band * (i + 1) / BAND_STEPS;
            g.setStroke(new BasicStroke(width));
            g.setColor(ColorAlpha.withAlpha(INK, Math.round(255 * BAND_ALPHA / BAND_STEPS)));
            g.draw(circle(0, 0, radius - width / 2));
        }
        pen.line(g, circle(0, 0, radius), INK, true, 1f);
        float tick = Math.min(radius / 2, scale * TICK_LENGTH);
        g.setStroke(new BasicStroke(pen.hair().getLineWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(ColorAlpha.withAlpha(INK, Math.round(255 * LINE_ALPHA)));
        for (int quarter = 0; quarter < 4; quarter++) {
            double angle = quarter * Math.PI / 2;
            float dx = (float) Math.cos(angle);
            float dy = (float) Math.sin(angle);
            g.draw(new Line2D.Float(dx * radius, dy * radius, dx * (radius - tick), dy * (radius - tick)));
        }
    }

    /** The line a strike's landings fall along, in the order they fall, with a head past the last. */
    private static void paintFall(Graphics2D g2, Pen pen, AimDraw.Ring first, AimDraw.Ring last, Color ink,
            boolean valid, int scale) {
        double length = Math.hypot(last.x() - first.x(), last.y() - first.y());
        if (length <= 0) {
            return;
        }
        float ux = (float) ((last.x() - first.x()) / length);
        float uy = (float) ((last.y() - first.y()) / length);
        float over = scale * FLIGHT_OVERRUN;
        float toX = last.x() + ux * (last.radius() + over);
        float toY = last.y() + uy * (last.radius() + over);
        Path2D.Float flight = new Path2D.Float();
        flight.moveTo(first.x() - ux * over, first.y() - uy * over);
        flight.lineTo(toX, toY);
        pen.line(g2, flight, ink, valid, FLIGHT_ALPHA);
        head(g2, pen, toX, toY, ux, uy, ink, scale);
    }

    /**
     * A flight from one edge of the board to the other: its two edges at its true width, and its middle headed the way
     * it flies.
     */
    private static void paintFlight(Graphics2D g2, Pen pen, AimDraw.Band band, Color ink, boolean valid, int scale) {
        double dx = band.toX() - band.fromX();
        double dy = band.toY() - band.fromY();
        double length = Math.hypot(dx, dy);
        if (length <= 0) {
            return;
        }
        float ux = (float) (dx / length);
        float uy = (float) (dy / length);
        float half = band.width() / 2;
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Float edge = new Path2D.Float();
            edge.moveTo(band.fromX() - uy * half * side, band.fromY() + ux * half * side);
            edge.lineTo(band.toX() - uy * half * side, band.toY() + ux * half * side);
            pen.line(g2, edge, ink, valid, 1f);
        }
        if (!valid) {
            return;
        }
        Path2D.Float middle = new Path2D.Float();
        middle.moveTo(band.fromX(), band.fromY());
        middle.lineTo(band.toX(), band.toY());
        pen.line(g2, middle, ink, true, FLIGHT_ALPHA);
        float step = scale * HEAD_STEP;
        for (float along = step / 2; along < length; along += step) {
            head(g2, pen, band.fromX() + ux * along, band.fromY() + uy * along, ux, uy, ink, scale);
        }
    }

    /** An arrowhead with its tip at the point, flying along the unit direction. */
    private static void head(Graphics2D g2, Pen pen, float x, float y, float ux, float uy, Color ink, int scale) {
        float head = scale * FLIGHT_HEAD;
        Path2D.Float arrow = new Path2D.Float();
        arrow.moveTo(x - ux * head - uy * head * HEAD_SPREAD, y - uy * head + ux * head * HEAD_SPREAD);
        arrow.lineTo(x, y);
        arrow.lineTo(x - ux * head + uy * head * HEAD_SPREAD, y - uy * head - ux * head * HEAD_SPREAD);
        pen.line(g2, arrow, ink, true, FLIGHT_ALPHA);
    }

    /**
     * A stretch of a lane: a field its width across between two edges. Lit where an enemy must be; faint where a crowd
     * would wait, with a bar across the lane where the stone stops it.
     */
    private static void paintTrail(Graphics2D g2, Pen pen, AimDraw.Trail trail, Color ink, boolean valid, int scale) {
        List<Vec2> points = trail.points();
        Path2D.Float along = new Path2D.Float();
        along.moveTo(points.getFirst().x(), points.getFirst().y());
        for (Vec2 point : points.subList(1, points.size())) {
            along.lineTo(point.x(), point.y());
        }
        boolean crowd = trail.role() == AimDraw.TrailRole.CROWD;
        g2.setStroke(new BasicStroke(trail.width(), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * (crowd ? TRAIL_CROWD_ALPHA : TRAIL_LIT_ALPHA))));
        g2.draw(along);
        pen.line(g2, edge(points, trail.width() / 2), ink, valid, LANDING_RING_ALPHA);
        pen.line(g2, edge(points, -trail.width() / 2), ink, valid, LANDING_RING_ALPHA);
        if (!crowd) {
            return;
        }
        Vec2 end = points.getLast();
        Vec2 before = points.get(points.size() - 2);
        double length = Math.hypot(end.x() - before.x(), end.y() - before.y());
        if (length > 0) {
            float nx = (float) (-(end.y() - before.y()) / length);
            float ny = (float) ((end.x() - before.x()) / length);
            float reach = trail.width() / 2 + scale * BAR_OVERHANG;
            g2.setStroke(new BasicStroke(scale * BAR_THICK, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(ink);
            g2.draw(new Line2D.Float((float) end.x() - nx * reach, (float) end.y() - ny * reach,
                    (float) end.x() + nx * reach, (float) end.y() + ny * reach));
        }
    }

    /** {@code points} moved {@code off} to their left, each by the way the lane runs through it. */
    private static Path2D.Float edge(List<Vec2> points, float off) {
        Path2D.Float edge = new Path2D.Float();
        for (int i = 0; i < points.size(); i++) {
            Vec2 before = points.get(Math.max(0, i - 1));
            Vec2 after = points.get(Math.min(points.size() - 1, i + 1));
            double dx = after.x() - before.x();
            double dy = after.y() - before.y();
            double length = Math.max(1e-6, Math.hypot(dx, dy));
            float x = (float) (points.get(i).x() + dy / length * off);
            float y = (float) (points.get(i).y() - dx / length * off);
            if (i == 0) {
                edge.moveTo(x, y);
            } else {
                edge.lineTo(x, y);
            }
        }
        return edge;
    }

    /** The cell a spell falls on: its outline and a faint field in it. */
    private static void paintCell(Graphics2D g2, Pen pen, AimDraw.Square cell, Color ink, boolean valid) {
        float corner = cell.side() * CELL_CORNER;
        Shape square = new RoundRectangle2D.Float(cell.x(), cell.y(), cell.side(), cell.side(), corner, corner);
        g2.setColor(ColorAlpha.withAlpha(ink, Math.round(255 * CELL_ALPHA)));
        g2.fill(square);
        pen.line(g2, square, ink, valid, 1f);
    }

    static double device(Graphics2D g2) {
        return Math.max(1e-6, g2.getTransform().getScaleX());
    }

    static Ellipse2D.Float circle(float x, float y, float radius) {
        return new Ellipse2D.Float(x - radius, y - radius, 2 * radius, 2 * radius);
    }
}
