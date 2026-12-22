package td.ui.being;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;

/** The masses every hand lays alike, each in one tone: a wing, a mark, a stripe, a flat face in the tone the hand gives it. */
final class FlatMasses {

    private static final Color WING_RIM = new Color(255, 255, 255, 150);
    /** Below this, a mark's surface is turned too far from the eye to show it. */
    private static final double MARK_SEEN = 0.08;
    private static final float FACET_EDGE = 0.5f;

    private FlatMasses() {
    }

    static void veil(Graphics2D g, Shape shape, BeingPart.Veil veil, double radius) {
        Composite composite = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.clamp(veil.alpha(), 0, 1)));
        g.setColor(veil.color());
        g.fill(shape);
        double r = Math.max(veil.across().length(), veil.up().length()) * radius;
        g.setColor(WING_RIM);
        g.setStroke(new BasicStroke((float) Math.max(0.6, r * 0.08), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
        g.setComposite(composite);
    }

    /** A flat mark on a surface, in one tone, while its surface faces the eye. */
    static void mark(Graphics2D g, BeingPart.Mark mark, double radius) {
        BeingPoint normal = mark.normal();
        if ((normal.y() * BeingPainter.LIFT + normal.z()) / (normal.length() * BeingPainter.VIEW_LENGTH) < MARK_SEEN) {
            return;
        }
        Path2D.Double line = new Path2D.Double();
        for (BeingPoint point : mark.path()) {
            if (line.getCurrentPoint() == null) {
                line.moveTo(point.x() * radius, point.screenY() * radius);
            } else {
                line.lineTo(point.x() * radius, point.screenY() * radius);
            }
        }
        g.setColor(mark.color());
        g.setStroke(new BasicStroke((float) Math.max(0.5, mark.width() * radius), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(line);
    }

    /** The side of a stripe that is turned to the eye, in its one tone. */
    static void band(Graphics2D g, BeingPart.Band band, double radius) {
        Shape shown = BeingOutlines.bandShown(band, radius);
        if (shown != null) {
            g.setColor(band.color());
            g.fill(shown);
        }
    }

    /** Whether a flat face whose outer side faces {@code normal} is turned to the eye. */
    static boolean shows(BeingPoint normal) {
        return normal.y() * BeingPainter.LIFT + normal.z() > 0;
    }

    /** A flat face that {@link #shows}, in one {@code tone}. */
    static void facet(Graphics2D g, Shape outline, Color tone) {
        g.setColor(tone);
        g.fill(outline);
        // Closes the hairline two faces that meet would leave between them.
        g.setStroke(new BasicStroke(FACET_EDGE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(outline);
    }
}
