package td.ui.tower;

import td.ui.paint.Glows;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * What keeps a tower alive while it stands there, painted live in board pixels: the sparks off a coil's ball, the magic
 * turning in a glass ball and a wave of light up a stone's runes. Each is a pure function of the wall clock and a seed,
 * so nothing is kept between frames.
 */
final class TowerLifeArt {

    /** An arc jumps about this often from each of a ball's sides, and shows for this long. */
    private static final double SPARK_SECONDS = 1.15;
    private static final double SPARK_SHOWS_SECONDS = 0.28;
    private static final int SPARK_SIDES = 3;
    /** An arc is redrawn this many times a second, which is what makes it crackle. */
    private static final double SPARK_JITTER_HZ = 24;
    private static final int SPARK_JOINTS = 5;
    private static final double SPARK_STROKE_CELLS = 0.028;
    private static final Color SPARK_HALO = new Color(0x8496ff);

    /** How fast each mote turns inside the ball, in radians a second, and how far out it rides. */
    private static final double[] SWIRL_SPEED = {1.3, -0.9, 0.6};
    private static final double[] SWIRL_REACH = {0.28, 0.52, 0.70};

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

    private static BasicStroke round(double width) {
        return new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    /**
     * Arcs jumping from the ball at {@code x, y}: each side's leaps once in a while toward a new bearing, up to
     * {@code reach} pixels long and drooping toward the coil; while one shows it is redrawn with new joints many times a
     * second and fades, and a fork leaves its middle.
     */
    static void sparks(Graphics2D g2, double x, double y, double reach, double scale, Color color, double seconds,
                       int seed) {
        long frame = (long) Math.floor(seconds * SPARK_JITTER_HZ);
        for (int side = 0; side < SPARK_SIDES; side++) {
            double t = seconds / SPARK_SECONDS + hash(seed, side) + side / (double) SPARK_SIDES;
            long jump = (long) Math.floor(t);
            double since = (t - jump) * SPARK_SECONDS;
            if (since >= SPARK_SHOWS_SECONDS) {
                continue;
            }
            double fade = 1 - since / SPARK_SHOWS_SECONDS;
            double bearing = hash(jump * 31 + side, seed) * 2 * Math.PI;
            double length = reach * (0.6 + 0.4 * hash(jump * 17 + side, seed + 1L));
            double droop = length * (0.3 + 0.9 * hash(jump * 13 + side, seed + 2L)) * TowerFoundations.LIFT;
            Path2D.Double arc = new Path2D.Double();
            Path2D.Double fork = new Path2D.Double();
            for (int i = 0; i <= SPARK_JOINTS; i++) {
                double u = (double) i / SPARK_JOINTS;
                double off = i == 0 || i == SPARK_JOINTS ? 0
                        : (hash(jump * 7 + i, frame * 3 + side) - 0.5) * length * 0.34;
                double px = x + Math.cos(bearing) * length * u - Math.sin(bearing) * off;
                double py = y + Math.sin(bearing) * length * u * 0.8 + Math.cos(bearing) * off + droop * u * u;
                if (i == 0) {
                    arc.moveTo(px, py);
                } else {
                    arc.lineTo(px, py);
                }
                if (i == 3) {
                    double turn = bearing + (hash(jump, frame + side) - 0.5) * 2.4;
                    fork.moveTo(px, py);
                    fork.lineTo(px + Math.cos(turn) * length * 0.3, py + Math.sin(turn) * length * 0.3);
                }
            }
            glow(g2, x, y, scale * 0.16, color, 0.8 * fade);
            g2.setStroke(round(scale * SPARK_STROKE_CELLS * 2.2));
            g2.setColor(faded(SPARK_HALO, 0.35 * fade));
            g2.draw(arc);
            g2.setStroke(round(scale * SPARK_STROKE_CELLS));
            g2.setColor(faded(color, 0.95 * fade));
            g2.draw(arc);
            g2.setStroke(round(scale * SPARK_STROKE_CELLS * 0.7));
            g2.draw(fork);
        }
    }

    /**
     * The magic inside a glass ball centred at {@code x, y}, kept inside {@code radius}: soft motes turning at their own
     * speeds, two wisps of light sweeping against each other, and the glass's glint over them.
     */
    static void swirl(Graphics2D g2, double x, double y, double radius, Color color, double seconds, int seed) {
        Shape clip = g2.getClip();
        g2.clip(new Ellipse2D.Double(x - radius, y - radius, radius * 2, radius * 2));
        for (int i = 0; i < SWIRL_SPEED.length; i++) {
            double a = seconds * SWIRL_SPEED[i] + hash(seed, i) * 2 * Math.PI;
            double pulse = 0.75 + 0.25 * Math.sin(seconds * 1.7 + i * 2.1);
            glow(g2, x + Math.cos(a) * radius * SWIRL_REACH[i], y + Math.sin(a) * radius * SWIRL_REACH[i] * 0.85,
                    radius * 0.62 * pulse, color, 0.62);
        }
        g2.setStroke(round(radius * 0.16));
        g2.setColor(faded(Color.WHITE, 0.5));
        double sweep = Math.toDegrees(seconds * 0.9) + hash(seed, 9) * 360;
        g2.draw(new Arc2D.Double(x - radius * 0.62, y - radius * 0.62, radius * 1.24, radius * 1.24, sweep, 100,
                Arc2D.OPEN));
        g2.setColor(faded(color, 0.6));
        g2.draw(new Arc2D.Double(x - radius * 0.34, y - radius * 0.34, radius * 0.68, radius * 0.68, -sweep * 1.6, 130,
                Arc2D.OPEN));
        g2.setClip(clip);
        g2.setColor(faded(Color.WHITE, 0.8));
        g2.fill(new Ellipse2D.Double(x - radius * 0.62, y - radius * 0.66, radius * 0.36, radius * 0.30));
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
