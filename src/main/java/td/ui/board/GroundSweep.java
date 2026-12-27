package td.ui.board;

import td.ui.paint.Easing;
import td.ui.paint.SweepReach;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Lays one picture of the ground over another inside a circle that widens, its edge soft. Only the edge is blended, so a
 * frame of it costs little more than the ground alone. The circle is laid in rings, and a ring in bands of whole rows:
 * plain rectangles, which cost a fraction of the same ring cut out by a clip.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundSweep {

    private static final int EDGE_RINGS = 14;
    /** In device pixels: how high a band is, so how coarse a step the border between two rings takes. */
    private static final int BAND = 4;

    private GroundSweep() {
    }

    /**
     * {@code over}, the picture of {@code layout} that comes, {@code swept} of the way out from the board pixel
     * {@code fromX, fromY}; {@code g2} draws in device pixels, as the picture does.
     */
    static void paint(Graphics2D g2, BufferedImage over, float fromX, float fromY, float swept, GroundPainter.Layout layout) {
        double x = fromX * layout.zoomX();
        double y = fromY * layout.zoomY();
        double cell = layout.scale() * layout.zoomX();
        double edge = SweepReach.EDGE * cell;
        double farthest = Math.hypot(Math.max(x, over.getWidth() - x), Math.max(y, over.getHeight() - y));
        double reach = SweepReach.of(swept, farthest / cell) * cell;
        Composite composite = g2.getComposite();
        for (int i = EDGE_RINGS; i >= 0; i--) {
            double inner = i == EDGE_RINGS ? 0 : reach - edge * (i + 1) / EDGE_RINGS;
            double outer = reach - edge * i / EDGE_RINGS;
            if (outer > 0) {
                float share = i == EDGE_RINGS ? 1f : (float) Easing.inOut((i + 0.5) / EDGE_RINGS);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, share));
                layRing(g2, over, x, y, inner, outer);
            }
        }
        g2.setComposite(composite);
    }

    /**
     * The part of {@code over} between two circles round {@code x, y}. Both are cut alike in every band, so where one
     * ring ends the next begins, with no pixel left out and none laid twice.
     */
    private static void layRing(Graphics2D g2, BufferedImage over, double x, double y, double inner, double outer) {
        for (int top = 0; top < over.getHeight(); top += BAND) {
            int bottom = Math.min(top + BAND, over.getHeight());
            double off = (top + bottom) / 2.0 - y;
            double half = halfAcross(outer, off);
            double hole = halfAcross(inner, off);
            if (hole > 0) {
                layBand(g2, over, x - half, x - hole, top, bottom);
                layBand(g2, over, x + hole, x + half, top, bottom);
            } else {
                layBand(g2, over, x - half, x + half, top, bottom);
            }
        }
    }

    /** Half the width of a circle {@code off} its middle: 0 where it doesn't reach. */
    private static double halfAcross(double radius, double off) {
        return radius <= Math.abs(off) ? 0 : Math.sqrt(radius * radius - off * off);
    }

    private static void layBand(Graphics2D g2, BufferedImage over, double from, double to, int top, int bottom) {
        int left = Math.clamp(Math.round(from), 0, over.getWidth());
        int right = Math.clamp(Math.round(to), 0, over.getWidth());
        if (left < right) {
            g2.drawImage(over, left, top, right, bottom, left, top, right, bottom, null);
        }
    }
}
