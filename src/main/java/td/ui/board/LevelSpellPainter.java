package td.ui.board;

import td.ui.render.BreachDraw;
import td.ui.render.LevelSpellDraw;
import td.ui.render.TetherDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.List;

/**
 * Paints what a level's own spells leave, plainly: a violet hairline thread and a ring round what the Tether holds, a
 * dark disc rimmed violet where the floor opened, the taken falling to its middle.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LevelSpellPainter {

    private static final Color THREAD = new Color(0xA0, 0x5A, 0xE6, 200);
    private static final Color RING_FILL = new Color(0xA0, 0x5A, 0xE6, 48);
    private static final Color HOLE = new Color(0x0C, 0x06, 0x16, 220);
    private static final float HAIRLINE = 1.5f;
    /** How wide a taken enemy is drawn as it starts to fall, in board pixels. */
    private static final float FALLING_SIZE = 9f;

    private LevelSpellPainter() {
    }

    static void paint(Graphics2D g2, LevelSpellDraw draw) {
        switch (draw) {
            case TetherDraw tether -> paintTether(g2, tether);
            case BreachDraw breach -> paintBreach(g2, breach);
        }
    }

    private static void paintBreach(Graphics2D g2, BreachDraw breach) {
        float r = breach.radius() * breach.open();
        if (r <= 0) {
            return;
        }
        Ellipse2D.Float hole = new Ellipse2D.Float(breach.x() - r, breach.y() - r, 2 * r, 2 * r);
        g2.setColor(HOLE);
        g2.fill(hole);
        g2.setStroke(new BasicStroke(HAIRLINE));
        g2.setColor(THREAD);
        g2.draw(hole);
        float left = 1 - breach.fall();
        if (left <= 0) {
            return;
        }
        List<Float> from = breach.fallingFrom();
        for (int i = 0; i + 1 < from.size(); i += 2) {
            float fx = breach.x() + (from.get(i) - breach.x()) * left;
            float fy = breach.y() + (from.get(i + 1) - breach.y()) * left;
            float size = FALLING_SIZE * left;
            g2.fill(new Ellipse2D.Float(fx - size, fy - size, 2 * size, 2 * size));
        }
    }

    private static void paintTether(Graphics2D g2, TetherDraw tether) {
        Ellipse2D.Float ring = new Ellipse2D.Float(tether.x() - tether.radius(), tether.y() - tether.radius(),
                2 * tether.radius(), 2 * tether.radius());
        g2.setStroke(new BasicStroke(HAIRLINE));
        g2.setColor(RING_FILL);
        g2.fill(ring);
        g2.setColor(THREAD);
        g2.draw(ring);
        g2.draw(new Line2D.Float(tether.anchorX(), tether.anchorY(), tether.x(), tether.y()));
    }
}
