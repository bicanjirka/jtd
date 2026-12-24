package td.ui.board;

import td.ui.paint.ColorAlpha;
import td.ui.paint.FlatShapes;
import td.ui.paint.HandPen;
import td.ui.paint.Stamps;
import td.ui.render.AimDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/** Paints what flies for a spell in hand: a plane's strike, a burning flight and a shot, each with the way it goes. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimWayArt {

    private static final float GLOW_WIDTH = 0.48f;
    private static final float FIELD_ALPHA = 0.06f;
    /** A Nuke's second rim inside its first. */
    private static final float NUKE_RIM_IN = 0.18f;
    private static final double LANDING_CLEAR = 0.36;
    private static final float WAY_ALPHA = 0.55f;
    /** A flight's wide heads, tapering to their tips: how far apart and how large, in cells. */
    private static final double SWEEP_GAP = 2.2;
    private static final double SWEEP = 0.5;
    private static final float FLIGHT_GLOW = 0.6f;
    private static final float FLIGHT_ALPHA = 0.28f;
    /** How far in a shot's sides glow, as a share of how far it hurts. */
    private static final float SHOT_GLOW = 0.7f;
    /** How near a landing, in cells, the way is lit. */
    private static final double NEAR_LANDING = 1.5;

    /** A strike's outline, its first landing at the origin and the others along +x. */
    private record StrikeLook(AimInk ink, List<Integer> alongSteps, List<Integer> radiusSteps, boolean nuke) {
    }

    private AimWayArt() {
    }

    /**
     * A strike: one outline round all its blasts, so what is safe is told at a glance, and the plane's way through their
     * middles from edge to edge, what flows along it brightest where the shells fall.
     */
    static void paintStrike(Graphics2D g2, AimDraw.Strike strike, AimInk ink, double flow) {
        int scale = ink.scale();
        AimDraw.Way way = strike.way();
        Color hue = ink.hue();
        AimDraw.Circle first = strike.landings().getFirst().circle();
        List<Integer> along = strike.landings().stream().map(landing -> ink.steps((float) Math.hypot(
                landing.circle().x() - first.x(), landing.circle().y() - first.y()))).toList();
        List<Integer> radii = strike.landings().stream().map(landing -> ink.steps(landing.circle().radius())).toList();
        boolean nuke = strike.landings().stream().anyMatch(landing -> landing.shell() == AimDraw.Shell.NUKE);
        float widest = ink.pixels(radii.stream().mapToInt(Integer::intValue).max().orElse(1)) + scale * HandPen.HALO;
        Stamps.paintTurned(g2, new StrikeLook(ink, along, radii, nuke), first.x(), first.y(), way.heading(),
                -widest, -widest, ink.pixels(along.getLast()) + widest, widest,
                g -> drawBlasts(g, along, radii, nuke, ink));

        g2.setStroke(new BasicStroke(HandPen.of(g2, scale).hair().getLineWidth() * 1.4f));
        g2.setColor(ColorAlpha.faded(hue, WAY_ALPHA));
        g2.draw(new Line2D.Float(way.fromX(), way.fromY(), way.toX(), way.toY()));
        chevrons(g2, strike, ink, flow);
        for (AimDraw.Landing landing : strike.landings()) {
            AimLandingArt.paint(g2, landing, ink);
        }
    }

    private static void drawBlasts(Graphics2D g, List<Integer> along, List<Integer> radii, boolean nuke,
                                   AimInk ink) {
        int scale = ink.scale();
        Color hue = ink.hue();
        Area blasts = blasts(along, radii, 0f, ink);
        if (!ink.valid()) {
            HandPen.of(g, scale).line(g, blasts, AimInk.BLOCKED, false, 1f);
            return;
        }
        g.setColor(ColorAlpha.faded(hue, FIELD_ALPHA * 1.4));
        g.fill(blasts);
        ink.rim(g, blasts, scale * GLOW_WIDTH, width -> AimInk.between(blasts, blasts(along, radii, width, ink)));
        if (nuke) {
            g.setStroke(new BasicStroke(scale * AimInk.RIM / 2));
            g.setColor(ColorAlpha.faded(hue, 0.95));
            g.draw(blasts(along, radii, scale * NUKE_RIM_IN, ink));
        }
    }

    /** The ground all the blasts cover, each drawn {@code in} by so much. */
    private static Area blasts(List<Integer> along, List<Integer> radii, float in, AimInk ink) {
        Area all = new Area();
        for (int i = 0; i < along.size(); i++) {
            // The first lies on the origin, though no distance is kept as none.
            float x = i == 0 ? 0f : ink.pixels(along.get(i));
            all.add(new Area(AimInk.circle(x, 0, Math.max(1f, ink.pixels(radii.get(i)) - in))));
        }
        return all;
    }

    private static void chevrons(Graphics2D g2, AimDraw.Strike strike, AimInk ink, double flow) {
        int scale = ink.scale();
        Color hue = ink.hue();
        AimDraw.Way way = strike.way();
        double length = way.length() / scale;
        double ux = Math.cos(way.heading());
        double uy = Math.sin(way.heading());
        Path2D.Double near = new Path2D.Double();
        Path2D.Double far = new Path2D.Double();
        for (double d = flow % AimTrailArt.CHEVRON_GAP; d < length; d += AimTrailArt.CHEVRON_GAP) {
            double x = way.fromX() + ux * d * scale;
            double y = way.fromY() + uy * d * scale;
            double nearest = Double.MAX_VALUE;
            for (AimDraw.Landing landing : strike.landings()) {
                nearest = Math.min(nearest, Math.hypot(landing.circle().x() - x, landing.circle().y() - y) / scale);
            }
            if (nearest >= LANDING_CLEAR) {
                (nearest < NEAR_LANDING ? near : far).append(AimTrailArt.chevron(x, y, ux, uy, scale), false);
            }
        }
        g2.setColor(ColorAlpha.faded(AimInk.WHITE, 0.9));
        g2.fill(near);
        g2.setColor(ColorAlpha.faded(hue, 0.5));
        g2.fill(far);
    }

    /** A flight from one edge of the board to the other: a rim along each side at its true width, and the way it sweeps. */
    static void paintFlight(Graphics2D g2, AimDraw.Flight flight, AimInk ink, double flow) {
        int scale = ink.scale();
        Color hue = ink.hue();
        AimDraw.Way way = flight.way();
        double length = way.length();
        if (length <= 0) {
            return;
        }
        AffineTransform board = g2.getTransform();
        g2.translate(way.fromX(), way.fromY());
        g2.rotate(way.heading());
        double half = flight.width() / 2;
        // Its ends run on past the edges, or a slanted flight would show them cut square inside the board.
        double from = -flight.width();
        double to = length + flight.width();
        for (int side = -1; side <= 1; side += 2) {
            Line2D.Double edge = new Line2D.Double(from, side * half, to, side * half);
            if (!ink.valid()) {
                HandPen.of(g2, scale).line(g2, edge, hue, false, 1f);
                continue;
            }
            glow(g2, hue, from, to, side * half, side * scale * FLIGHT_GLOW);
            ink.edge(g2, edge, new Rectangle2D.Double(from, side > 0 ? half - scale * AimInk.RIM : -half, to - from,
                    scale * AimInk.RIM));
        }
        if (ink.valid()) {
            g2.setColor(ColorAlpha.faded(hue, 0.6));
            double s = SWEEP * scale;
            Path2D.Double sweeps = new Path2D.Double();
            for (double d = flow % SWEEP_GAP * scale; d < length + s; d += SWEEP_GAP * scale) {
                sweeps.append(FlatShapes.polygon(new double[] {d, 0}, new double[] {d - s * 1.3, s * 1.6},
                        new double[] {d - s * 0.7, 0}, new double[] {d - s * 1.3, -s * 1.6}), false);
            }
            g2.fill(sweeps);
        }
        g2.setTransform(board);
    }

    /**
     * The glow from {@code edge} across the way {@code deep} inwards, less than nothing toward a lesser side. One gradient,
     * for it runs far across the board, at a length no picture of it can be kept for.
     */
    private static void glow(Graphics2D g2, Color hue, double from, double to, double edge, double deep) {
        g2.setPaint(new GradientPaint(0f, (float) edge, ColorAlpha.faded(hue, FLIGHT_ALPHA), 0f, (float) (edge - deep),
                ColorAlpha.faded(hue, 0)));
        g2.fill(new Rectangle2D.Double(from, Math.min(edge, edge - deep), to - from, Math.abs(deep)));
    }

    /** A shot's way to the enemy it is aimed at, as wide as it hurts whoever else it passes. */
    static void paintShot(Graphics2D g2, AimDraw.Shot shot, AimInk ink, double flow) {
        int scale = ink.scale();
        Color hue = ink.hue();
        AimDraw.Way way = shot.way();
        float reach = shot.reach();
        float length = (float) way.length();
        AffineTransform board = g2.getTransform();
        g2.translate(way.fromX(), way.fromY());
        g2.rotate(way.heading());
        Shape strip = strip(length, reach, 0f);
        if (ink.valid()) {
            g2.setColor(ColorAlpha.faded(hue, FIELD_ALPHA * 1.6));
            g2.fill(strip);
            glow(g2, hue, 0, length, reach, reach * SHOT_GLOW);
            glow(g2, hue, 0, length, -reach, -reach * SHOT_GLOW);
            ink.edge(g2, strip, AimInk.between(strip, strip(length, reach, scale * AimInk.RIM)));
            g2.setStroke(new BasicStroke(HandPen.of(g2, scale).hair().getLineWidth() * 1.4f));
            g2.setColor(ColorAlpha.faded(hue, WAY_ALPHA));
            g2.draw(new Line2D.Float(0, 0, length, 0));
            double gap = 2 * AimTrailArt.CHEVRON_GAP * scale;
            for (double d = flow * 2 * scale % gap; d < length - reach; d += gap) {
                g2.setColor(ColorAlpha.faded(AimInk.WHITE, 0.35 + 0.55 * d / length));
                g2.fill(AimTrailArt.chevron(d, 0, 1, 0, scale));
            }
        } else {
            HandPen.of(g2, scale).line(g2, strip, hue, false, 1f);
        }
        g2.setTransform(board);
    }

    private static Shape strip(float length, float reach, float in) {
        float half = Math.max(0.5f, reach - in);
        return new RoundRectangle2D.Float(-half, -half, length + 2 * half, 2 * half, 2 * half, 2 * half);
    }
}
