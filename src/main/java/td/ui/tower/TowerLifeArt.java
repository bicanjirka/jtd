package td.ui.tower;

import td.ui.paint.Glows;

import java.awt.Color;
import java.awt.Graphics2D;

/** What a tower's live paint shares: a steady hash, a faded colour, a soft glow. Nothing is kept between frames. */
final class TowerLifeArt {

    /**
     * How far a level circle the nest and the birds fly on is flattened on screen, so they read as circling a spire; the
     * board's own projection would leave it round.
     */
    static final double ORBIT_SQUASH = 0.62;

    private TowerLifeArt() {
    }

    /** A number in 0..1 that depends only on {@code a} and {@code b}. */
    static double hash(long a, long b) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    static Color faded(Color color, double alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                (int) Math.round(Math.clamp(alpha, 0, 1) * 255));
    }

    static void glow(Graphics2D g2, double x, double y, double radius, Color color, double alpha) {
        if (radius <= 0 || alpha <= 0) {
            return;
        }
        Glows.paint(g2, x, y, radius, color, alpha);
    }
}
