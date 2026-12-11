package td.ui.enemy;

import td.ui.paint.Glows;
import td.ui.render.EnemyBarsDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

/** Paints the gold lock on a bar that it can't fill past: the bar behind it barred, the lock dropping onto it as it is put on. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class EnemySealArt {

    /** In board pixels. */
    private static final float BARRED = 1.2f;
    private static final float GLOW = 7f;
    private static final float GLOW_ALPHA = 0.8f;
    /** How much larger it is as it comes down. */
    private static final float DROPS = 1.6f;

    private EnemySealArt() {
    }

    static void paint(Graphics2D g, EnemyBarsDraw.Seal seal, float x, float end, float y) {
        float h = EnemyBarArt.CAPSULE_HEIGHT + BARRED;
        g.setColor(EnemyBarArt.EDGE);
        g.fill(new RoundRectangle2D.Float(x, y - h / 2, end - x + BARRED, h, h, h));
        if (seal.strains() || seal.pressed() < 1f) {
            Glows.paint(g, x, y, GLOW * (2f - seal.pressed()), EnemyBarArt.NOTCH, GLOW_ALPHA);
        }
        float up = 1f - seal.pressed();
        float grown = 1f + up * up * DROPS;
        Stroke stroke = g.getStroke();
        g.translate(x, y);
        g.scale(grown, grown);
        Arc2D.Float shackle = new Arc2D.Float(-1.5f, -4.3f, 3f, 4.4f, 0, 180, Arc2D.OPEN);
        g.setColor(EnemyBarArt.EDGE);
        g.setStroke(new BasicStroke(2f));
        g.draw(shackle);
        g.fill(new RoundRectangle2D.Float(-3.1f, -2.4f, 6.2f, 5.4f, 1.4f, 1.4f));
        g.setColor(EnemyBarArt.NOTCH);
        g.setStroke(new BasicStroke(0.9f));
        g.draw(shackle);
        g.fill(new RoundRectangle2D.Float(-2.5f, -1.8f, 5f, 4.2f, 0.8f, 0.8f));
        g.setColor(EnemyBarArt.EDGE);
        g.fill(new Rectangle2D.Float(-0.5f, -0.6f, 1f, 1.9f));
        g.scale(1 / grown, 1 / grown);
        g.translate(-x, -y);
        g.setStroke(stroke);
    }
}
