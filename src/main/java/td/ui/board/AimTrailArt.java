package td.ui.board;

import td.path.Vec2;
import td.ui.paint.ColorAlpha;
import td.ui.paint.FlatShapes;
import td.ui.paint.HandPen;
import td.ui.render.AimDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints a stretch of a lane an aim speaks of, and the chevrons that flow along whatever has a way. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class AimTrailArt {

    /** What flows along a way: chevrons this far apart and this large, in cells. */
    static final double CHEVRON_GAP = 0.5;
    private static final double CHEVRON = 0.12;
    /** A stretch of a lane: how strong its field is where an enemy must be, and at the end of a waiting crowd. */
    private static final float PREY_ALPHA = 0.18f;
    private static final float CROWD_ALPHA = 0.3f;
    private static final int CROWD_STEPS = 6;

    private AimTrailArt() {
    }

    /**
     * A stretch of a lane between two edges: lit alike where an enemy must be; where a crowd would wait, ever stronger
     * toward the stone that stops it, with what flows along it walking up to it.
     */
    static void paintTrail(Graphics2D g2, AimDraw.Trail trail, AimInk ink, double flow) {
        int scale = ink.scale();
        Color hue = ink.hue();
        List<Vec2> points = trail.points();
        boolean crowd = trail.role() == AimDraw.TrailRole.CROWD;
        if (crowd) {
            double length = lengthOf(points);
            for (int i = 0; i < CROWD_STEPS; i++) {
                double from = length * i / CROWD_STEPS;
                fill(g2, trail, from(points, from), ColorAlpha.faded(hue, CROWD_ALPHA / CROWD_STEPS));
            }
        } else {
            fill(g2, trail, from(points, 0), ColorAlpha.faded(hue, PREY_ALPHA));
        }
        HandPen pen = HandPen.of(g2, scale);
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Float edge = edge(points, side * trail.width() / 2);
            g2.setStroke(new BasicStroke(scale * AimInk.RIM * 0.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g2.setColor(ColorAlpha.faded(hue, crowd ? 0.7 : 0.95));
            g2.draw(edge);
            if (!crowd) {
                g2.setStroke(pen.hair());
                g2.setColor(AimInk.WHITE);
                g2.draw(edge);
            }
        }
        if (crowd) {
            walk(g2, points, hue, flow, scale);
        }
    }

    private static void fill(Graphics2D g2, AimDraw.Trail trail, Path2D along, Color ink) {
        g2.setStroke(new BasicStroke(trail.width(), BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g2.setColor(ink);
        g2.draw(along);
    }

    private static void walk(Graphics2D g2, List<Vec2> points, Color hue, double flow, int scale) {
        double length = lengthOf(points);
        double gap = CHEVRON_GAP * scale;
        double at = flow % CHEVRON_GAP * scale;
        double walked = 0;
        for (int i = 1; i < points.size(); i++) {
            Vec2 from = points.get(i - 1);
            Vec2 to = points.get(i);
            double leg = Math.hypot(to.x() - from.x(), to.y() - from.y());
            for (; at <= walked + leg && leg > 0; at += gap) {
                double t = (at - walked) / leg;
                g2.setColor(ColorAlpha.faded(hue, 0.3 + 0.7 * at / length));
                g2.fill(chevron(from.x() + (to.x() - from.x()) * t, from.y() + (to.y() - from.y()) * t,
                        (to.x() - from.x()) / leg, (to.y() - from.y()) / leg, scale));
            }
            walked += leg;
        }
    }

    private static double lengthOf(List<Vec2> points) {
        double length = 0;
        for (int i = 1; i < points.size(); i++) {
            length += Math.hypot(points.get(i).x() - points.get(i - 1).x(), points.get(i).y() - points.get(i - 1).y());
        }
        return length;
    }

    /** The line through {@code points} past the first {@code from} of it. */
    private static Path2D from(List<Vec2> points, double from) {
        Path2D.Double part = new Path2D.Double();
        double walked = 0;
        boolean begun = false;
        for (int i = 1; i < points.size(); i++) {
            Vec2 a = points.get(i - 1);
            Vec2 b = points.get(i);
            double leg = Math.hypot(b.x() - a.x(), b.y() - a.y());
            if (leg > 0 && walked + leg > from) {
                double start = Math.max(0, (from - walked) / leg);
                if (!begun) {
                    part.moveTo(a.x() + (b.x() - a.x()) * start, a.y() + (b.y() - a.y()) * start);
                    begun = true;
                }
                part.lineTo(b.x(), b.y());
            }
            walked += leg;
        }
        return part;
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

    /** A chevron at {@code x}, {@code y} pointing along {@code ux}, {@code uy}. */
    static Shape chevron(double x, double y, double ux, double uy, int scale) {
        double s = CHEVRON * scale;
        return FlatShapes.polygon(new double[] {x + ux * s, y + uy * s},
                new double[] {x - ux * s / 2 - uy * s, y - uy * s / 2 + ux * s},
                new double[] {x, y},
                new double[] {x - ux * s / 2 + uy * s, y - uy * s / 2 - ux * s});
    }
}
