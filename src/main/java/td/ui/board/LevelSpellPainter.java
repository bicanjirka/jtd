package td.ui.board;

import td.ui.render.LevelSpellDraw;
import td.ui.render.TetherDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/** Paints what a level's own spells hold, plainly: a violet hairline thread and a ring round what it holds. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class LevelSpellPainter {

    private static final Color THREAD = new Color(0xA0, 0x5A, 0xE6, 200);
    private static final Color RING_FILL = new Color(0xA0, 0x5A, 0xE6, 48);
    private static final float HAIRLINE = 1.5f;

    private LevelSpellPainter() {
    }

    static void paint(Graphics2D g2, LevelSpellDraw draw) {
        switch (draw) {
            case TetherDraw tether -> paintTether(g2, tether);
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
