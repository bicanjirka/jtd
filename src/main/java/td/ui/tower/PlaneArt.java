package td.ui.tower;

import td.ui.render.PlaneDraw;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;

/**
 * An Air Strike's plane as a draft: a flat dart seen from above, two tones split along its spine, a hairline edge, and
 * its shadow on the ground below, offset as the board's light falls.
 */
final class PlaneArt {

    private static final Color LIT = new Color(0xe4dccb);
    private static final Color SHADED = new Color(0xb3a993);
    private static final Color EDGE = new Color(0x3a352c);
    private static final Color SHADOW = new Color(0, 0, 0, 60);
    /** The dart's outline on a span of one, nose toward +x: half of it, mirrored across the spine. */
    private static final double[][] HALF = {{0.5, 0}, {0.08, 0.1}, {-0.05, 0.5}, {-0.2, 0.5}, {-0.16, 0.08},
            {-0.42, 0.06}, {-0.5, 0.2}, {-0.56, 0.2}, {-0.5, 0}};
    private static final float EDGE_WIDTH = 1f;

    private PlaneArt() {
    }

    static void paint(Graphics2D g2, PlaneDraw plane) {
        Object hint = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        AffineTransform kept = g2.getTransform();
        g2.translate(plane.x() + plane.high() * 0.6, plane.y() + plane.high());
        g2.rotate(plane.heading());
        g2.scale(plane.span(), plane.span());
        g2.setColor(SHADOW);
        g2.fill(half(1));
        g2.fill(half(-1));
        g2.setTransform(kept);
        g2.translate(plane.x(), plane.y());
        g2.rotate(plane.heading());
        g2.scale(plane.span(), plane.span());
        g2.setColor(LIT);
        g2.fill(half(-1));
        g2.setColor(SHADED);
        g2.fill(half(1));
        g2.setColor(EDGE);
        g2.setStroke(new BasicStroke(EDGE_WIDTH / plane.span()));
        g2.draw(half(1));
        g2.draw(half(-1));
        g2.setTransform(kept);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, hint);
    }

    /** One half of the dart, on the side {@code side} gives: 1 below the spine, -1 above. */
    private static Path2D half(int side) {
        Path2D path = new Path2D.Double();
        path.moveTo(HALF[0][0], HALF[0][1]);
        for (int i = 1; i < HALF.length; i++) {
            path.lineTo(HALF[i][0], HALF[i][1] * side);
        }
        path.closePath();
        return path;
    }
}
