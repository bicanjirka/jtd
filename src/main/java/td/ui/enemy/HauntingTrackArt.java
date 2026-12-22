package td.ui.enemy;

import td.path.Vec2;
import td.ui.being.BeingPainter;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Noise;
import td.ui.render.EnemyLook;
import td.ui.render.HauntingTrackDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Paints the stretch the Haunting walks: a runner of its own torn cloth, unrolled along the lane as it is hurt there. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class HauntingTrackArt {

    private static final Color PALE = new Color(0xE2F5EA);
    private static final Color GLASS = BossLooks.of(EnemyLook.HAUNTING).light();
    private static final Color CLOTH = new Color(0x8BA69A);
    private static final Color FOLD = new Color(0x56716A);
    private static final int SHARDS = 9;
    /** Half as wide as the runner is, in cells: where it began and at its other end. */
    private static final double OLD_WIDTH = 0.23;
    private static final double WIDTH = 0.38;
    /** How deep its edges are torn at most, of half its width there. */
    private static final double TORN = 0.5;
    /** From one tear in an edge to the next, about, in steps of the lane: the other edge is torn between them. */
    private static final double TEARS_APART = 5;
    /** How far its ends are frayed, in steps of the lane. */
    private static final double FRAYED = 0.9;

    private HauntingTrackArt() {
    }

    /** The runner grows inside its frame; whole, it lies free of it and light passes over it, and crossed, it is drawn shut. */
    static void paint(Graphics2D g2, HauntingTrackDraw draw, int scale) {
        double shut = Easing.out(draw.closed()) / 2;
        double to = draw.closed() > 0f ? 1 - shut : draw.covered();
        boolean isWhole = draw.whole() >= 0f;
        if (!isWhole) {
            Stroke stroke = g2.getStroke();
            frame(g2, draw, scale);
            g2.setStroke(stroke);
        }
        if (to > shut) {
            runner(g2, draw, shut, to, scale);
            if (!isWhole) {
                across(g2, draw, to, PALE, 1, scale);
            }
        }
        if (isWhole && draw.whole() < 1f) {
            shards(g2, draw, draw.whole(), scale);
        }
    }

    private static void runner(Graphics2D g2, HauntingTrackDraw draw, double from, double to, int scale) {
        double fresh = draw.whole() >= 0f ? 1 - draw.whole() : 0;
        // Drawn shut, it is drawn thin too.
        double left = 1 - draw.closed() * draw.closed();
        List<Vec2> course = draw.course();
        int last = course.size() - 1;
        double first = from * last;
        double end = to * last;
        g2.setColor(BeingPainter.mix(CLOTH, PALE, 0.7 * fresh));
        g2.fill(cloth(course, first, end, scale, left));
        g2.setColor(BeingPainter.mix(FOLD, PALE, 0.5 * fresh));
        g2.fill(fold(course, first, end, scale, left));
    }

    /** The cloth from {@code from} to {@code to}, in steps of {@code course}, {@code left} of its width. */
    private static Path2D.Double cloth(List<Vec2> course, double from, double to, int scale, double left) {
        List<double[]> high = edge(course, from, to, scale, left, -1);
        List<double[]> low = edge(course, from, to, scale, left, 1).reversed();
        List<double[]> corners = new ArrayList<>(high);
        double deep = Math.min(FRAYED, (to - from) / 3);
        fray(corners, course, to - deep, high.getLast(), low.getFirst());
        corners.addAll(low);
        fray(corners, course, from + deep, low.getLast(), high.getFirst());
        return FlatShapes.polygon(corners.toArray(double[][]::new));
    }

    /** The darker fold along one of its edges, which swells and thins along it. */
    private static Path2D.Double fold(List<Vec2> course, double from, double to, int scale, double left) {
        List<double[]> corners = new ArrayList<>(edge(course, from, to, scale, left, 1));
        for (double place = to; place > from; place = Math.max(from, Math.ceil(place) - 1)) {
            double ends = Math.min(1, Math.min(place - from, to - place) / 2);
            double deep = (0.4 + 0.2 * Math.sin(place * 0.7)) * ends;
            corners.add(aside(course, place, wide(course, place) * left * (1 - deep) * scale));
        }
        return FlatShapes.polygon(corners.toArray(double[][]::new));
    }

    private static double wide(List<Vec2> course, double place) {
        return OLD_WIDTH + (WIDTH - OLD_WIDTH) * Math.sqrt(place / (course.size() - 1));
    }

    /** The edge on {@code side} of the cloth: whole for long stretches, torn between them, the same however far it is unrolled. */
    private static List<double[]> edge(List<Vec2> course, double from, double to, int scale, double left, int side) {
        TreeMap<Double, Double> torn = new TreeMap<>();
        torn.put(from, 0.0);
        torn.put(to, 0.0);
        for (int i = (int) Math.floor(from) + 1; i < to; i++) {
            torn.put((double) i, 0.0);
        }
        for (int i = 0; i * TEARS_APART < course.size(); i++) {
            int seed = 2 * i + (side + 1) / 2;
            double at = (i + (side > 0 ? 0.25 : 0.75) + 0.3 * (Noise.of(seed + 31) - 0.5)) * TEARS_APART;
            double before = at - 0.3 - 0.9 * Noise.of(seed + 7);
            double after = at + 0.25;
            if (before > from && after < to) {
                torn.subMap(before, after).clear();
                torn.put(before, 0.0);
                torn.put(at, TORN * (0.55 + 0.45 * Noise.of(seed + 63)));
                torn.put(after, 0.1);
            }
        }
        List<double[]> corners = new ArrayList<>();
        torn.forEach((place, deep) -> corners.add(aside(course, place, side * wide(course, place) * left * (1 - deep) * scale)));
        return corners;
    }

    /** The end of the cloth from {@code a} across to {@code b}, torn as far in as {@code to}. */
    private static void fray(List<double[]> corners, List<Vec2> course, double to, double[] a, double[] b) {
        double[] in = aside(course, to, 0);
        double midX = (a[0] + b[0]) / 2;
        double midY = (a[1] + b[1]) / 2;
        for (int i = 1; i < 4; i++) {
            double x = a[0] + (b[0] - a[0]) * i / 4;
            double y = a[1] + (b[1] - a[1]) * i / 4;
            double torn = i == 2 ? 0.15 : i == 1 ? 1 : 0.7;
            corners.add(new double[] {x + (in[0] - midX) * torn, y + (in[1] - midY) * torn});
        }
    }

    /** {@code out} pixels aside of {@code course} at {@code place}. */
    private static double[] aside(List<Vec2> course, double place, double out) {
        Vec2 at = at(course, place / (course.size() - 1));
        int i = Math.min(course.size() - 2, (int) place);
        Vec2 a = normal(course, i);
        Vec2 b = normal(course, i + 1);
        double share = place - i;
        return new double[] {at.x() + (a.x() + (b.x() - a.x()) * share) * out, at.y() + (a.y() + (b.y() - a.y()) * share) * out};
    }

    private static void frame(Graphics2D g2, HauntingTrackDraw draw, int scale) {
        g2.setColor(EnemyEffects.faded(GLASS, 0.5));
        g2.setStroke(band(scale * 0.045));
        for (int side = -1; side <= 1; side += 2) {
            g2.draw(rail(draw.course(), side * scale * 0.4));
        }
        across(g2, draw, 0, PALE, 0.8, scale);
        across(g2, draw, 1, PALE, 0.8, scale);
        if (!draw.half()) {
            across(g2, draw, 0.5, GLASS, 0.45, scale);
        }
    }

    private static BasicStroke band(double wide) {
        return new BasicStroke((float) wide, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);
    }

    /** What the seams at both its ends burst into. */
    private static void shards(Graphics2D g2, HauntingTrackDraw draw, double t, int scale) {
        double out = Easing.out(t) * scale * 1.5;
        double length = scale * 0.45 * (1 - t);
        g2.setColor(EnemyEffects.faded(PALE, 1 - t));
        for (int end = 0; end < 2; end++) {
            Vec2 at = at(draw.course(), end);
            for (int i = 0; i < SHARDS; i++) {
                double a = EnemyEffects.TAU * (i + 0.6 * Noise.of(i + 20 * end)) / SHARDS;
                double far = out * (0.5 + 0.5 * Noise.of(i + 7));
                double x = at.x() + Math.cos(a) * far;
                double y = at.y() + Math.sin(a) * far;
                g2.fill(FlatShapes.sliver(x, y, x + Math.cos(a) * length, y + Math.sin(a) * length, scale * 0.12));
            }
        }
    }

    private static void across(Graphics2D g2, HauntingTrackDraw draw, double share, Color color, double alpha, int scale) {
        Vec2 at = at(draw.course(), share);
        Vec2 off = normal(draw.course(), (int) Math.round(share * (draw.course().size() - 1)));
        double r = scale * 0.44;
        g2.setColor(EnemyEffects.faded(color, alpha));
        g2.fill(FlatShapes.sliver(at.x() - off.x() * r, at.y() - off.y() * r, at.x() + off.x() * r, at.y() + off.y() * r, scale * 0.16));
    }

    /** {@code share} of the way along {@code course}. */
    static Vec2 at(List<Vec2> course, double share) {
        double along = Easing.clamp01(share) * (course.size() - 1);
        int i = Math.min(course.size() - 2, (int) along);
        Vec2 a = course.get(i);
        Vec2 b = course.get(i + 1);
        return new Vec2(a.x() + (b.x() - a.x()) * (along - i), a.y() + (b.y() - a.y()) * (along - i));
    }

    /** One pixel aside of {@code course} at its point {@code i}. */
    static Vec2 normal(List<Vec2> course, int i) {
        Vec2 a = course.get(Math.max(0, i - 1));
        Vec2 b = course.get(Math.min(course.size() - 1, i + 1));
        double far = Math.max(1e-6, Math.hypot(b.x() - a.x(), b.y() - a.y()));
        return new Vec2(-(b.y() - a.y()) / far, (b.x() - a.x()) / far);
    }

    private static Path2D.Double rail(List<Vec2> course, double out) {
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < course.size(); i++) {
            Vec2 off = normal(course, i);
            FlatShapes.to(path, course.get(i).x() + off.x() * out, course.get(i).y() + off.y() * out);
        }
        return path;
    }
}
