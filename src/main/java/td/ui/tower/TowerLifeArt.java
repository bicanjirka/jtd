package td.ui.tower;

import td.ui.paint.Glows;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * What keeps a tower alive while it stands there, painted live in board pixels: a wave of light up a stone's runes. It
 * is a pure function of the wall clock, so nothing is kept between frames.
 */
final class TowerLifeArt {

    /** A wave of light climbs the runes once in this long; this many radians of it fit in a cell of screen height. */
    private static final double RUNE_SECONDS = 4.2;
    private static final double RUNE_WAVE = 9.0;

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

    /**
     * One rune's glow at {@code x, y}; {@code climb} is how far up the screen it stands above the cell's centre, in
     * cells, so the runes of one stone light one after another from the foot up, then rest.
     */
    static void rune(Graphics2D g2, double x, double y, double radius, Color color, double seconds, double climb) {
        double wave = Math.sin(2 * Math.PI * seconds / RUNE_SECONDS - climb * RUNE_WAVE);
        double lit = Math.max(0, wave);
        glow(g2, x, y, radius * (0.8 + 0.5 * lit), color, 0.85 * lit * lit);
        glow(g2, x, y, radius * 0.45, Color.WHITE, 0.55 * lit * lit * lit);
    }
}
