package td.ui.tower;

import td.ui.paint.Easing;

import java.awt.Color;
import java.awt.geom.Ellipse2D;

/** What the effects' live paint shares: a colour mixed or faded, a steady hash, a disc. */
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
}
