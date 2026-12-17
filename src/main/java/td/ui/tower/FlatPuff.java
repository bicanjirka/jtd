package td.ui.tower;

import td.ui.paint.ColorAlpha;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/** One puff of a blast in three flat tones: all of it in shadow, its lit body, a dome of light on its top. */
final class FlatPuff {

    /** A puff of radius 1, up and down flattened: all of it, its body lit up and to the left, the light on its top. */
    private static final Area WHOLE = new Area(new Ellipse2D.Double(-1, -0.9, 2, 1.8));
    private static final Area BODY = cut(WHOLE, new Ellipse2D.Double(-1.18, -1.2, 2.1, 1.85), true);
    private static final Area CREST = cut(WHOLE, new Ellipse2D.Double(-1.05, -1.25, 1.7, 1.25), true);
    /** What of each tone the next leaves to be seen, and a little under it: filling less than all of it costs less. */
    private static final Shape SHADED = new Path2D.Double(cut(WHOLE, new Ellipse2D.Double(-1.14, -1.16, 2.02, 1.77), false));
    private static final Shape LIT = new Path2D.Double(cut(BODY, new Ellipse2D.Double(-1.01, -1.21, 1.62, 1.17), false));
    private static final Shape TOP = new Path2D.Double(CREST);

    private FlatPuff() {
    }

    /** A puff {@code r} large round {@code x, y}. */
    static void paint(Graphics2D g, double x, double y, double r, Color shade, Color body, Color light, double alpha) {
        AffineTransform cloud = g.getTransform();
        g.translate(x, y);
        g.scale(r, r);
        fill(g, SHADED, shade, alpha);
        fill(g, LIT, body, alpha);
        fill(g, TOP, light, alpha);
        g.setTransform(cloud);
    }

    private static void fill(Graphics2D g, Shape shape, Color color, double alpha) {
        g.setColor(ColorAlpha.faded(color, alpha));
        g.fill(shape);
    }

    /** What of {@code shape} lies within {@code light}, or without it. */
    private static Area cut(Area shape, Ellipse2D light, boolean within) {
        Area left = new Area(shape);
        if (within) {
            left.intersect(new Area(light));
        } else {
            left.subtract(new Area(light));
        }
        return left;
    }
}
