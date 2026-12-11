package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.VigilFlame;
import td.ui.render.VigilWindowDraw;
import td.util.ThreadConfined;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Path2D;

/** Paints the window of light the Vigil's candles throw on the ground: six pointed petals, flat as stained glass. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class VigilWindowArt {

    /** A petal's corners round its middle line, as how far out and how far round each is: near, waist, shoulder, tip. */
    private static final double NEAR = 0.3;
    private static final double WAIST = 0.62;
    private static final double WAIST_ROUND = 0.44;
    private static final double CATCHING = 0.4;

    /** Where a petal starts, how far out it reaches and the way it points. */
    record Petal(double x, double y, double reach, double angle) {
    }

    private VigilWindowArt() {
    }

    static void paint(Graphics2D g2, VigilWindowDraw window) {
        Stroke stroke = g2.getStroke();
        Color lead = VigilArt.light(false);
        float line = window.radius() * 0.014f;
        double whole = 1 - window.flown();
        for (int i = 0; i < window.petals().size(); i++) {
            VigilFlame flame = window.petals().get(i);
            double angle = window.turn() + i * VigilArt.SIXTH;
            double fly = Easing.out(window.flown()) * window.radius() * 1.6;
            Petal at = new Petal(window.x() + Math.cos(angle) * fly, window.y() + Math.sin(angle) * fly * VigilArt.TILT,
                window.radius(), angle + window.flown() * (i % 2 == 0 ? 0.6 : -0.6));
            double lit = Math.max(flame.lit(), CATCHING * flame.catching() * flame.catching());
            petal(g2, at, lead, 0.07 * whole * window.alpha());
            if (lit > 0) {
                petal(g2, at, VigilArt.colorOf(flame), 0.62 * lit * whole * window.alpha());
            }
            g2.setStroke(new BasicStroke(line * (lit > 0 ? 1.6f : 1f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(EnemyEffects.faded(flame.lit() > 0 ? BeingPainter.mix(VigilArt.colorOf(flame), Color.WHITE, 0.45) : lead,
                    (0.3 + 0.65 * flame.lit()) * whole * window.alpha()));
            g2.draw(outline(at));
        }
        g2.setStroke(stroke);
    }

    /** A petal lit, its two halves in two tones. */
    static void petal(Graphics2D g2, Petal at, Color color, double alpha) {
        double[] near = corner(at, NEAR, 0);
        double[] tip = corner(at, 1, 0);
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.WHITE, 0.25), alpha));
        g2.fill(FlatShapes.polygon(near, corner(at, WAIST, -WAIST_ROUND), tip));
        g2.setColor(EnemyEffects.faded(BeingPainter.mix(color, Color.BLACK, 0.18), alpha));
        g2.fill(FlatShapes.polygon(near, corner(at, WAIST, WAIST_ROUND), tip));
    }

    private static Path2D.Double outline(Petal at) {
        return FlatShapes.polygon(corner(at, NEAR, 0), corner(at, WAIST, -WAIST_ROUND), corner(at, 1, 0), corner(at, WAIST, WAIST_ROUND));
    }

    private static double[] corner(Petal at, double out, double round) {
        return new double[] {at.x() + Math.cos(at.angle() + round) * out * at.reach(), at.y() + Math.sin(at.angle() + round) * out * at.reach() * VigilArt.TILT};
    }
}
