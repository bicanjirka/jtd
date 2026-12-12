package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.BossLook;
import td.ui.paint.BossLooks;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.paint.SceneLight;
import td.ui.render.EnemyLook;
import td.ui.render.MinotaurBossDraw;
import td.ui.render.MinotaurHornDraw;
import td.ui.render.MinotaurThreadDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints the Minotaur's thread and the horn tips its stopped charges leave. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class MinotaurArt {

    private static final BossLook LOOK = BossLooks.of(EnemyLook.MINOTAUR);
    /** The thread's glow and its line, as shares of a cell. */
    private static final float GLOW_WIDTH = 0.22f;
    private static final float LINE_WIDTH = 0.05f;

    private MinotaurArt() {
    }

    static void paintOf(Graphics2D g2, MinotaurBossDraw draw, int scale, SceneLight light) {
        switch (draw) {
            case MinotaurThreadDraw thread -> paintThread(g2, thread, scale);
            case MinotaurHornDraw horn -> paintHorn(g2, horn);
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
