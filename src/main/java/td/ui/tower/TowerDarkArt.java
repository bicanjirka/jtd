package td.ui.tower;

import td.ui.paint.BossLooks;
import td.ui.paint.ColorAlpha;
import td.ui.paint.Easing;
import td.ui.paint.Glows;
import td.ui.paint.Stamps;
import td.ui.render.TowerDarkDraw;
import td.ui.render.TowerWakeDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/** Paints a tower of light put out: dark, a violet thread drawn across its lamp; and the light that wakes it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class TowerDarkArt {

    private static final Color DARK = new Color(0x050308);
    private static final Color THREAD = BossLooks.lamp(0);
    private static final Color LIGHT = new Color(0xFFE9B0);
    private static final double LENS_UP = 0.3;
    /** How far round its middle a dark tower's mark reaches, in cells: its glow's reach and its lift. */
    private static final double DARK_REACH = 1.05;

    private TowerDarkArt() {
    }

    /** A tower put out all the way, at a cell size: every one alike, so one kept picture of it stands for all. */
    private record Out(int cell) {
    }

    static void paint(Graphics2D g2, TowerDarkDraw dark, int c) {
        if (dark.gone() >= 1f) {
            Stamps.paint(g2, new Out(c), dark.x(), dark.y(), DARK_REACH * c, g -> paintDark(g, 0, 0, 1f, c));
            return;
        }
        paintDark(g2, dark.x(), dark.y(), dark.gone(), c);
    }

    private static void paintDark(Graphics2D g2, double x, double lensY, float gone, int c) {
        double y = lensY - LENS_UP * c;
        for (int i = 0; i < 2; i++) {
            Glows.paint(g2, x, y, c * 0.7, DARK, 0.75 * gone);
        }
        double wide = c * 0.27 * Easing.out(gone);
        Stroke stroke = g2.getStroke();
        Path2D.Double thread = new Path2D.Double();
        thread.moveTo(x - wide, y - c * 0.1);
        thread.lineTo(x + wide, y + c * 0.06);
        g2.setStroke(new BasicStroke((float) (c * 0.045), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(THREAD, (int) (150 * gone)));
        g2.draw(thread);
        double knot = c * 0.05;
        g2.fill(new Rectangle2D.Double(x - knot, y - c * 0.03 - knot, knot * 2, knot * 2));
        g2.setStroke(stroke);
    }

    static void paint(Graphics2D g2, TowerWakeDraw wake, int c) {
        double toY = wake.y() - LENS_UP * c;
        double headX = wake.fromX() + (wake.x() - wake.fromX()) * wake.run();
        double headY = wake.fromY() + (toY - wake.fromY()) * wake.run();
        double left = 1 - wake.flared();
        double length = Math.max(1, Math.hypot(wake.x() - wake.fromX(), toY - wake.fromY()));
        double tail = Math.min(length * wake.run(), c * 5);
        double tailX = headX - (wake.x() - wake.fromX()) / length * tail;
        double tailY = headY - (toY - wake.fromY()) / length * tail;
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (c * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(ColorAlpha.withAlpha(LIGHT, (int) (220 * left * left)));
        g2.draw(new Line2D.Double(tailX, tailY, headX, headY));
        g2.setStroke(stroke);
        if (wake.run() < 1f) {
            Glows.paint(g2, headX, headY, c * 0.6, LIGHT, 0.9);
        } else {
            double out = Easing.out(wake.flared());
            Glows.paint(g2, wake.x(), toY, c * (0.8 + 2 * out), LIGHT, 0.6 * left * left);
            Glows.paint(g2, wake.x(), toY, c * 0.4, Color.WHITE, 0.7 * left * left);
        }
    }
}
