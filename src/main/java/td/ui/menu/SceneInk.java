package td.ui.menu;

import td.ui.paint.Tones;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/** The strokes the scenes share: a sky, a soft light, a tone between two. */
final class SceneInk {

    private SceneInk() {
    }

    /** Fills the menu from {@code top} down to {@code bottom}. */
    static void backdrop(Graphics2D g, SceneView view, Color top, Color bottom) {
        g.setPaint(new LinearGradientPaint(0, 0, 0, view.height(), new float[] {0, 1}, new Color[] {top, bottom}));
        g.fill(new Rectangle2D.Double(0, 0, view.width(), view.height()));
    }

    /** A round light, {@code strength} at its middle and nothing at {@code radius}. */
    static void glow(Graphics2D g, double x, double y, double radius, Color color, double strength) {
        double held = Math.clamp(strength, 0, 1);
        if (held < 0.004 || radius < 1) {
            return;
        }
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) radius, new float[] {0, 0.35f, 0.7f, 1},
                new Color[] {faded(color, held), faded(color, held * 0.52), faded(color, held * 0.13), faded(color, 0)}));
        g.fill(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
    }

    static Color faded(Color color, double share) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(255 * Math.clamp(share, 0, 1)));
    }

    static Color between(Color from, Color to, double share) {
        return Tones.toward(from, to, (float) Math.clamp(share, 0, 1));
    }

    /** {@code value} carried round into 0 to {@code length}. */
    static double wrapped(double value, double length) {
        return value - Math.floor(value / length) * length;
    }

    /** 1 where {@code away} is 0, falling smoothly to nothing at {@code reach}. */
    static double near(double away, double reach) {
        double share = Math.clamp(1 - Math.abs(away) / reach, 0, 1);
        return share * share * (3 - 2 * share);
    }
}
