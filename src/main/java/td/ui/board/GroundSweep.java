package td.ui.board;

import td.ui.paint.Easing;
import td.ui.render.BoardDark;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

/**
 * Lays one picture of the ground over another inside a circle that widens, its edge soft. Only the edge is blended, so a
 * frame of it costs little more than the ground alone.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundSweep {

    /** In cells. */
    private static final double EDGE = 4.5;
    private static final int EDGE_RINGS = 14;

    private GroundSweep() {
    }

    /** {@code g2} draws in device pixels, as both pictures of {@code layout} are. */
    static void paint(Graphics2D g2, BufferedImage over, BoardDark dark, GroundPainter.Layout layout) {
        double x = dark.x() * layout.zoomX();
        double y = dark.y() * layout.zoomY();
        double edge = EDGE * layout.scale() * layout.zoomX();
        double farthest = Math.hypot(Math.max(x, over.getWidth() - x), Math.max(y, over.getHeight() - y));
        double reach = (farthest + edge) * Easing.out(dark.swept());
        Composite composite = g2.getComposite();
        Shape clip = g2.getClip();
        for (int i = EDGE_RINGS; i >= 0; i--) {
            double inner = i == EDGE_RINGS ? 0 : reach - edge * (i + 1) / EDGE_RINGS;
            double outer = i == EDGE_RINGS ? reach - edge : reach - edge * i / EDGE_RINGS;
            if (outer > 0) {
                float share = i == EDGE_RINGS ? 1f : (float) Easing.inOut((i + 0.5) / EDGE_RINGS);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, share));
                g2.clip(ring(x, y, inner, outer));
                g2.drawImage(over, 0, 0, null);
                g2.setClip(clip);
            }
        }
        g2.setComposite(composite);
    }

    private static Shape ring(double x, double y, double inner, double outer) {
        Area ring = new Area(new Ellipse2D.Double(x - outer, y - outer, outer * 2, outer * 2));
        if (inner > 0) {
            ring.subtract(new Area(new Ellipse2D.Double(x - inner, y - inner, inner * 2, inner * 2)));
        }
        return ring;
    }
}
