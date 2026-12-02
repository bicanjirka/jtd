package td.ui.tower;

import td.ui.paint.Easing;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;

/** What the effects' live paint shares: a colour mixed or faded, a steady hash, a disc lying on the ground. */
final class ParticleArt {

    private ParticleArt() {
    }

    static Color mix(Color a, Color b, double t) {
        double s = Easing.clamp01(t);
        return new Color((int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * s),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * s),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * s));
    }

    static double hash(int seed, int i) {
        return TowerLifeArt.hash(seed, i);
    }

    static Color faded(Color color, double alpha) {
        return TowerLifeArt.faded(color, alpha);
    }

    static Ellipse2D disc(double x, double y, double r) {
        return new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
    }

    /** A flat disc on the ground. */
    static void flat(Graphics2D g2, double x, double y, double r, Color color, double alpha) {
        if (r > 0 && alpha > 0) {
            g2.setColor(faded(color, alpha));
            g2.fill(disc(x, y, r));
        }
    }
}
