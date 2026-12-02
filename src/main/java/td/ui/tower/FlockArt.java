package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.render.FlockDraw;
import td.ui.render.FlockLook;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * The birds over a quiet Aerie, painted live in board pixels: a pure function of the wall clock, the tick clock for
 * their coming and going, and a seed, so nothing is kept between frames.
 */
final class FlockArt {

    /** Birds come in from this many rings out and this many cells higher, and flee to these. */
    private static final double BIRD_COME_FROM = 5.0;
    private static final double BIRD_COME_HIGH = 1.2;
    private static final double BIRD_FLEE_TO = 7.0;
    private static final double BIRD_FLEE_HIGH = 1.8;
    /** How far a bird's ring breathes in and out as it circles, a share of the ring. */
    private static final double BIRD_WANDER = 0.10;

    private FlockArt() {
    }

    /** How many birds of {@code look} circle a tower of {@code tier}: more as it grows. */
    static int birdCount(FlockLook look, int tier) {
        int base = switch (look) {
            case EAGLES -> 1;
            case CROWS -> 3;
            case TERNS, EMBERS -> 2;
        };
        return base + (tier >= 2 ? 1 : 0) + (tier >= 3 ? 1 : 0);
    }

    /** How a flock looks and flies. */
    private enum Flock {
        TERNS(new Color(0xe4f6fc), 0.14, 3.2, 0.85, 1, false, 0, false),
        EMBERS(new Color(0xff9a6a), 0.10, 5.0, 1.35, 1, false, 0.9, false),
        CROWS(new Color(0x8f9aa8), 0.15, 2.4, 0.7, -1, true, 0, false),
        EAGLES(new Color(0xfff3d0), 0.22, 1.1, 0.45, 1, false, 0, true);

        private final Color color;
        private final double span;
        private final double flapHz;
        private final double speed;
        private final int turn;
        private final boolean ragged;
        private final double trail;
        private final boolean glides;

        Flock(Color color, double span, double flapHz, double speed, int turn, boolean ragged, double trail,
              boolean glides) {
            this.color = color;
            this.span = span;
            this.flapHz = flapHz;
            this.speed = speed;
            this.turn = turn;
            this.ragged = ragged;
            this.trail = trail;
            this.glides = glides;
        }

        Color color() {
            return this.color;
        }

        double span() {
            return this.span;
        }

        double flapHz() {
            return this.flapHz;
        }

        double speed() {
            return this.speed;
        }

        int turn() {
            return this.turn;
        }

        boolean ragged() {
            return this.ragged;
        }

        double trail() {
            return this.trail;
        }

        boolean glides() {
            return this.glides;
        }
    }

    private static Flock flockOf(FlockLook look) {
        return switch (look) {
            case TERNS -> Flock.TERNS;
            case EMBERS -> Flock.EMBERS;
            case CROWS -> Flock.CROWS;
            case EAGLES -> Flock.EAGLES;
        };
    }

    /**
     * The birds circling a quiet Aerie's top. Each keeps its own ring, height, speed and wing beat, all from the seed,
     * so two towers never fly alike; they come in one after another from far and high, and scatter, climbing and
     * beating faster, once the tower fights. They circle wider and higher than the nest, so its missiles and the birds
     * read as two rings, not one crowd.
     */
    static void birds(Graphics2D g2, FlockDraw birds) {
        Flock flock = flockOf(birds.look());
        double scale = birds.cellPixels();
        double seconds = birds.seconds();
        int seed = birds.seed();
        FlockPresence presence = new FlockPresence(birds.arrived(), birds.leaving());
        int count = birds.count();
        for (int i = 0; i < count; i++) {
            double h1 = TowerLifeArt.hash(seed, i);
            double h2 = TowerLifeArt.hash(seed + 7L, i);
            double h3 = TowerLifeArt.hash(seed + 13L, i);
            double in = presence.in(i, count);
            double out = presence.out(TowerLifeArt.hash(seed + 29L, i));
            if (in <= 0 || out >= 1) {
                continue;
            }
            double far = 1 - Easing.inOut(in);
            double away = Math.pow(out, 1.6);
            double wander = 1 + BIRD_WANDER * Math.sin(seconds * (0.25 + 0.2 * h1) + h3 * 6.28);
            double ring = (0.70 + 0.25 * h1) * wander * (1 + BIRD_COME_FROM * far + BIRD_FLEE_TO * away) * scale;
            int turn = flock.ragged() && i % 3 == 2 ? -flock.turn() : flock.turn();
            double a = turn * seconds * flock.speed() * (0.8 + 0.4 * h2) + h3 * 2 * Math.PI;
            double rise = 0.55 + 0.35 * h2 + 0.03 * Math.sin(seconds * 0.9 + i * 2.1) + BIRD_COME_HIGH * far
                    + BIRD_FLEE_HIGH * Math.pow(out, 1.3);
            double x = birds.centerX() + Math.cos(a) * ring;
            double y = birds.centerY() + Math.sin(a) * ring * TowerLifeArt.ORBIT_SQUASH - TowerFoundations.LIFT * rise * scale;
            double along = Math.atan2(turn * Math.cos(a) * TowerLifeArt.ORBIT_SQUASH, -turn * Math.sin(a));
            double outward = Math.atan2(Math.sin(a) * TowerLifeArt.ORBIT_SQUASH - TowerFoundations.LIFT * 0.6, Math.cos(a));
            double inward = outward + Math.PI;
            double heading = turnToward(turnToward(along, inward, 0.6 * far), outward, Math.min(1, out * 2.5));
            double beat = Math.sin(2 * Math.PI * flock.flapHz() * (1 + out * 1.5) * seconds + h1 * 6.28);
            if (flock.glides() && out == 0 && Math.sin(seconds * 0.8 + i * 1.9) < 0.55) {
                beat = 0.25;
            }
            double near = 0.85 + 0.15 * Math.sin(a);
            double alpha = Math.min(1, in * 4) * Math.min(1, (1 - out) * 3.5);
            bird(g2, flock, x, y, heading, beat, flock.span() * scale * near, alpha);
        }
    }

    /** {@code from} turned {@code share} of the short way toward {@code to}. */
    private static double turnToward(double from, double to, double share) {
        double d = Math.atan2(Math.sin(to - from), Math.cos(to - from));
        return from + d * share;
    }

    /**
     * One bird with open wings drawn as strokes and a slim body, so it never reads as one of the nest's filled darts; a
     * ragged bird's wing tips fray into a second, shorter feather.
     */
    private static void bird(Graphics2D g2, Flock flock, double x, double y, double heading, double beat, double span,
                             double alpha) {
        AffineTransform save = g2.getTransform();
        Stroke stroke = g2.getStroke();
        g2.translate(x, y);
        g2.rotate(heading);
        if (flock.trail() > 0) {
            TowerLifeArt.glow(g2, -span * 0.5, 0, span * flock.trail(), flock.color(), 0.5 * alpha);
        }
        double reach = span / 2 * (0.70 + 0.30 * Math.abs(beat));
        double sweep = span * (0.10 + 0.22 * beat);
        g2.setColor(TowerLifeArt.faded(flock.color(), alpha));
        g2.setStroke(new BasicStroke((float) (span * 0.10), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double wing = new Path2D.Double();
            wing.moveTo(0, 0);
            wing.quadTo(span * 0.10, side * reach * 0.5, -sweep, side * reach);
            if (flock.ragged()) {
                wing.moveTo(-sweep * 0.6, side * reach * 0.72);
                wing.lineTo(-sweep * 0.6 - span * 0.14, side * reach * 0.78);
            }
            g2.draw(wing);
        }
        g2.fill(new Ellipse2D.Double(-span * 0.16, -span * 0.06, span * 0.30, span * 0.12));
        g2.setStroke(stroke);
        g2.setTransform(save);
    }
}
