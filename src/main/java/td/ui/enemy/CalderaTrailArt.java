package td.ui.enemy;

import td.path.Vec2;
import td.ui.paint.BossLooks;
import td.ui.paint.FlatShapes;
import td.ui.paint.Glows;
import td.ui.paint.Noise;
import td.ui.render.CalderaTrailDraw;
import td.ui.render.EnemyLook;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.util.List;

/** Paints the lava the Caldera leaves on its path: a dark band between jagged molten banks, brightest near it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class CalderaTrailArt {

    private static final Color CINDER = BossLooks.of(EnemyLook.CALDERA).dark();
    private static final Color TRAIL_EMBER = new Color(0xC24A1C);
    private static final Color HOT = new Color(0xFF9A3C);
    private static final int GLOW_EVERY = 9;

    private CalderaTrailArt() {
    }

    static void paint(Graphics2D g2, CalderaTrailDraw trail) {
        List<Vec2> course = trail.course();
        if (course.size() < 2) {
            return;
        }
        for (int i = 1; i < course.size(); i += GLOW_EVERY) {
            double hot = 1 - (double) i / course.size();
            Glows.paint(g2, course.get(i).x(), course.get(i).y(), trail.width() * 2, HOT, 0.4 * hot * trail.alpha());
        }
        g2.setColor(EnemyEffects.faded(CINDER, 0.6 * trail.alpha()));
        g2.fill(band(trail, 1, 1));
        bank(g2, trail, TRAIL_EMBER, 1, 0.62);
        bank(g2, trail, HOT, 0.6, 0.78);
    }

    /** Both banks of the first {@code share} of it, in as far as {@code inner} of its width. */
    private static void bank(Graphics2D g2, CalderaTrailDraw trail, Color color, double share, double inner) {
        Path2D.Double banks = band(trail, share, 1);
        banks.append(band(trail, share, inner), false);
        banks.setWindingRule(Path2D.WIND_EVEN_ODD);
        g2.setColor(EnemyEffects.faded(color, trail.alpha()));
        g2.fill(banks);
    }

    /** The first {@code share} of it, {@code wide} as wide as it is. */
    private static Path2D.Double band(CalderaTrailDraw trail, double share, double wide) {
        double end = (trail.course().size() - 1) * share;
        int last = (int) Math.ceil(end);
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i <= last; i++) {
            corner(path, trail, i, 1, wide * thinning(trail, i));
        }
        for (int i = last; i >= 0; i--) {
            corner(path, trail, i, -1, wide * thinning(trail, i));
        }
        path.closePath();
        return path;
    }

    /** What is left of its width at bend {@code i}: less, steadily, as the boss walks on. */
    private static double thinning(CalderaTrailDraw trail, int i) {
        double age = i == 0 ? 0 : i - 1 + trail.into();
        return Math.sqrt(Math.max(0, 1 - age / (trail.course().size() - 1)));
    }

    /** On to the corner of bend {@code i} on {@code side}, {@code wide} as far out as the lava first was, but for its own jag. */
    private static void corner(Path2D path, CalderaTrailDraw trail, int i, int side, double wide) {
        List<Vec2> course = trail.course();
        Vec2 at = course.get(i);
        Vec2 ahead = course.get(Math.max(i - 1, 0));
        Vec2 back = course.get(Math.min(i + 1, course.size() - 1));
        double dx = ahead.x() - back.x();
        double dy = ahead.y() - back.y();
        double length = Math.max(0.01, Math.hypot(dx, dy));
        double jag = Noise.of((trail.first() - i) * 2 + (side + 1) / 2);
        double out = side * wide * trail.width() / 2 * (0.7 + 0.6 * jag);
        FlatShapes.to(path, at.x() - dy / length * out, at.y() + dx / length * out);
    }
}
