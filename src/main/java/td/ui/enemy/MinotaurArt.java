package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.MinotaurBossDraw;
import td.ui.render.MinotaurChargeDraw;
import td.ui.render.MinotaurHornDraw;
import td.ui.render.MinotaurImpactDraw;
import td.ui.render.MinotaurThreadDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Paints the Minotaur's thread, the horn tips its stopped charges leave, the crack it charges glowing and shedding dust,
 * and a wall it goes through bursting.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MinotaurArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MINOTAUR);
    /** The thread's glow and its line, as shares of a cell. */
    private static final float GLOW_WIDTH = 0.22f;
    private static final float LINE_WIDTH = 0.05f;
    /** As shares of a cell: the trace along the straight, the crack's glow at its first step and what each step adds. */
    private static final float TRACE_WIDTH = 0.07f;
    private static final double GLOW_FIRST = 0.34;
    private static final double GLOW_STEP = 0.16;
    private static final double MOTE = 0.045;
    /** Where an impact's bulge gives way to its burst, and its burst to the dust thinning. */
    private static final float BULGES = 0.2f;
    private static final float BURSTS = 0.6f;
    private static final double RING_CELLS = 2.2;

    private MinotaurArt() {
    }

    static void paintOf(Graphics2D g2, MinotaurBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case MinotaurThreadDraw thread -> paintThread(g2, thread, scale);
            case MinotaurHornDraw horn -> paintHorn(g2, horn);
            case MinotaurChargeDraw charge -> paintCharge(g2, charge, scale);
            case MinotaurImpactDraw impact -> paintImpact(g2, impact, scale);
        }
    }

    private static void paintCharge(Graphics2D g2, MinotaurChargeDraw charge, int scale) {
        Stroke stroke = g2.getStroke();
        if (charge.trace() > 0f) {
            g2.setStroke(new BasicStroke(TRACE_WIDTH * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(EnemyEffects.faded(LOOK.light(true), 0.22 * charge.trace()));
            g2.draw(new Line2D.Float(charge.fromX(), charge.fromY(), charge.x(), charge.y()));
            g2.setStroke(stroke);
        }
        if (charge.glow() > 0) {
            Glows.paint(g2, charge.x(), charge.y(), (GLOW_FIRST + GLOW_STEP * charge.glow()) * scale, LOOK.light(true),
                    0.3 + 0.16 * charge.glow());
            Glows.paint(g2, charge.x(), charge.y(), GLOW_FIRST * 0.5 * scale, LOOK.material().lit(), 0.2 * charge.glow());
        }
        // The dust slides out of the crack towards the run and down, each mote a fall of its own.
        double alongX = -charge.towardY();
        double alongY = charge.towardX();
        for (int i = 0; i < charge.motes(); i++) {
            double fall = (charge.fallen() + i * 0.382) % 1.0;
            double along = (((i * 0.618) % 1.0) - 0.5) * 0.8;
            double out = 0.08 + 0.42 * Easing.out(fall);
            double x = charge.x() + (charge.towardX() * out + alongX * along) * scale;
            double y = charge.y() + (charge.towardY() * out + alongY * along + 0.22 * fall) * scale;
            double r = MOTE * scale * (1.2 - 0.6 * fall);
            g2.setColor(EnemyEffects.faded(LOOK.material().lit(), 0.85 * (1 - fall)));
            g2.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        }
    }

    private static void paintImpact(Graphics2D g2, MinotaurImpactDraw impact, int scale) {
        float share = impact.share();
        double heading = Math.atan2(impact.acrossY(), impact.acrossX());
        AffineTransform board = g2.getTransform();
        if (share < BURSTS) {
            float swell = Math.min(1f, share / BULGES);
            float gone = share < BULGES ? 0f : (share - BULGES) / (BURSTS - BULGES);
            g2.translate(impact.x(), impact.y());
            g2.rotate(heading);
            double thick = (0.12 + 0.26 * swell) * scale;
            double length = (0.9 + 0.2 * swell) * scale;
            g2.setColor(EnemyEffects.faded(LOOK.material().lit(), (0.5 + 0.5 * swell) * (1 - gone)));
            g2.fill(new RoundRectangle2D.Double(-thick / 2, -length / 2, thick, length, thick, thick));
            g2.setTransform(board);
            Glows.paint(g2, impact.x(), impact.y(), 0.9 * scale, LOOK.light(true), 0.7 * swell * (1 - gone));
        }
        if (share >= BULGES) {
            double burst = Easing.out(Math.min(1.0, (share - BULGES) / (1 - BULGES)));
            double radius = (0.3 + (RING_CELLS - 0.3) * burst) * scale;
            Stroke stroke = g2.getStroke();
            g2.setStroke(new BasicStroke((float) (0.32 * (1 - burst) + 0.06) * scale));
            g2.setColor(EnemyEffects.faded(LOOK.material().lit(), 0.6 * (1 - burst)));
            g2.draw(new Ellipse2D.Double(impact.x() - radius, impact.y() - radius * 0.75, 2 * radius, 1.5 * radius));
            g2.setStroke(stroke);
            double thins = share < BURSTS ? 1 : 1 - (share - BURSTS) / (1 - BURSTS);
            for (int i = 0; i < 6; i++) {
                double angle = i * EnemyEffects.TAU / 6 + 0.4;
                double far = radius * (0.45 + 0.1 * (i % 3));
                double r = (0.28 + 0.1 * (i % 2)) * scale * (0.6 + 0.6 * burst);
                g2.setColor(EnemyEffects.faded(LOOK.material().dark(), 0.35 * thins));
                g2.fill(new Ellipse2D.Double(impact.x() + Math.cos(angle) * far - r, impact.y() + Math.sin(angle) * far * 0.75 - r * 0.7,
                        2 * r, 1.4 * r));
            }
        }
    }

    private static void paintThread(Graphics2D g2, MinotaurThreadDraw thread, int scale) {
        List<Vec2> line = thread.line();
        double length = 0;
        for (int i = 1; i < line.size(); i++) {
            length += distance(line.get(i - 1), line.get(i));
        }
        double gap = Easing.out(thread.snapped());
        double shown = length * thread.drawn();
        // Snapped, it whips back from its middle towards both ends.
        double opensFrom = length * 0.5 * (1 - gap);
        Path2D.Float path = new Path2D.Float();
        stretch(path, line, 0, Math.min(shown, gap > 0 ? opensFrom : shown));
        if (gap > 0) {
            stretch(path, line, length - opensFrom, shown);
        }
        float alpha = thread.strength() * (float) (1 - gap);
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke(GLOW_WIDTH * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(LOOK.light(false), 0.3f * alpha));
        g2.draw(path);
        g2.setStroke(new BasicStroke(BossShapes.stroke(g2, LINE_WIDTH * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(EnemyEffects.faded(LOOK.light(false), alpha));
        g2.draw(path);
        g2.setStroke(stroke);
    }

    /** Adds to {@code path} the stretch of {@code line} from {@code from} to {@code to} along it. */
    private static void stretch(Path2D.Float path, List<Vec2> line, double from, double to) {
        if (to <= from) {
            return;
        }
        double walked = 0;
        boolean begun = false;
        for (int i = 1; i < line.size() && walked < to; i++) {
            Vec2 a = line.get(i - 1);
            Vec2 b = line.get(i);
            double piece = distance(a, b);
            if (walked + piece > from && piece > 0) {
                Vec2 start = along(a, b, Math.max(0, (from - walked) / piece));
                Vec2 end = along(a, b, Math.min(1, (to - walked) / piece));
                if (!begun) {
                    path.moveTo(start.x(), start.y());
                    begun = true;
                }
                path.lineTo(end.x(), end.y());
            }
            walked += piece;
        }
    }

    private static void paintHorn(Graphics2D g2, MinotaurHornDraw horn) {
        AffineTransform board = g2.getTransform();
        g2.translate(horn.x(), horn.y());
        g2.rotate(horn.turn());
        double l = horn.size();
        double w = l * 0.28;
        g2.setColor(EnemyEffects.faded(LOOK.material().dark(), 0.6f));
        g2.fill(FlatShapes.polygon(new double[] {-l * 0.5, w * 0.6}, new double[] {l * 0.5, w * 0.5}, new double[] {-l * 0.4, w * 1.4}));
        g2.setColor(LOOK.material().lit());
        g2.fill(FlatShapes.polygon(new double[] {-l * 0.5, -w}, new double[] {l * 0.1, -w * 0.7}, new double[] {l * 0.5, 0},
                new double[] {-l * 0.1, w * 0.2}, new double[] {-l * 0.5, w}));
        g2.setTransform(board);
    }

    private static double distance(Vec2 a, Vec2 b) {
        return Math.hypot(b.x() - a.x(), b.y() - a.y());
    }

    private static Vec2 along(Vec2 a, Vec2 b, double share) {
        return new Vec2(a.x() + (b.x() - a.x()) * share, a.y() + (b.y() - a.y()) * share);
    }
}
