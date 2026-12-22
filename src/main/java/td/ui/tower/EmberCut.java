package td.ui.tower;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * An ember bird on the wing, seen from above, broad-winged and cut in flat fire: deep at the wing tips and the tail,
 * flame along the wings, hot down its body, its head the palest. No light round it, so its outline stays a bird's.
 */
final class EmberCut {

    static final Color FLAME = new Color(0xff8a3c);
    private static final Color HOT = new Color(0xffd07a);
    static final Color CORE = new Color(0xfff4d8);
    static final Color DEEP = new Color(0xd8441e);
    /** The flame reaches this far out along a wing, a share of its length; past it the wing is deep. */
    private static final double FLAME_SHARE = 0.72;

    private EmberCut() {
    }

    /** Along {@code +x}, {@code s} pixels across, its wings at {@code beat} (1 up, 0 level, -1 down). */
    static void flying(Graphics2D g, double beat, double s) {
        // A raised wing comes toward the eye and folds back; one pressed down reaches forward, and stays the longer.
        double reach = s / 2 * (1 - (beat > 0 ? 0.36 : 0.2) * Math.abs(beat));
        double tip = -s * (0.1 + 0.12 * beat);
        g.setColor(DEEP);
        g.fill(tail(s));
        for (int side = -1; side <= 1; side += 2) {
            g.fill(wing(s, side * reach, tip, 1));
        }
        g.setColor(FLAME);
        for (int side = -1; side <= 1; side += 2) {
            g.fill(wing(s, side * reach, tip, FLAME_SHARE));
        }
        g.setColor(HOT);
        Path2D.Double body = new Path2D.Double();
        body.moveTo(0.27 * s, 0);
        body.curveTo(0.2 * s, 0.085 * s, 0, 0.07 * s, -0.12 * s, 0);
        body.curveTo(0, -0.07 * s, 0.2 * s, -0.085 * s, 0.27 * s, 0);
        body.closePath();
        g.fill(body);
        g.setColor(CORE);
        double r = 0.065 * s;
        g.fill(new Ellipse2D.Double(0.17 * s - r, -r, 2 * r, 2 * r));
    }

    /** One wing out to {@code reach} across, its tip at {@code tip} along, or its inner {@code share}. */
    private static Path2D wing(double s, double reach, double tip, double share) {
        double front = 0.14 * s;
        double back = -0.12 * s;
        double end = front + (tip - front) * share;
        Path2D.Double wing = new Path2D.Double();
        wing.moveTo(front, 0);
        wing.quadTo(front + (end - front) * 0.1, reach * share * 0.62, end, reach * share);
        wing.quadTo(back + (end - back) * 0.2, reach * share * 0.6, back, 0);
        wing.closePath();
        return wing;
    }

    /** A tail that is one tongue of fire. */
    private static Path2D tail(double s) {
        Path2D.Double tail = new Path2D.Double();
        tail.moveTo(-0.08 * s, 0.05 * s);
        tail.quadTo(-0.24 * s, 0.08 * s, -0.36 * s, 0);
        tail.quadTo(-0.24 * s, -0.08 * s, -0.08 * s, -0.05 * s);
        tail.closePath();
        return tail;
    }
}
