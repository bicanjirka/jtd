package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.Stamps;
import td.ui.render.FlockDraw;
import td.ui.render.FlockLook;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * The birds over an Aerie, seen from above and turned along their heading: wings of two flat tones, the trailing
 * feathers darker, a body, a head and a tail of their kind, and a soft shadow on the ground below. Each bird is a kept
 * picture per flock, wing pose, heading step and size step, placed whole; where it flies is a pure function of the wall
 * clock, the tick clock for its coming in, and a seed.
 */
final class FlockArt {

    /** Birds come in from this many rings out and this many cells higher. */
    private static final double BIRD_COME_FROM = 5.0;
    private static final double BIRD_COME_HIGH = 1.2;
    /** How far a full gust carries a bird downwind, in cells for each cell it flies high. */
    private static final double WIND_DRIFT = 0.12;
    /** A gust this strong or stronger bends a beating bird's heading a step. */
    private static final float WIND_BENDS = 0.5f;
    /** How far a bird's ring breathes in and out as it circles, a share of the ring. */
    private static final double BIRD_WANDER = 0.10;
    private static final int HEADINGS = 16;
    /** A ring is read in this many arcs for the heading along it, far finer than the heading steps. */
    private static final int RING_BINS = 256;
    private static final int[][] ALONG_STEPS = alongSteps();
    /** A bird nearer the eye is drawn larger; its span is kept in this many steps. */
    private static final int SIZE_STEPS = 4;
    private static final double NEAR_SWING = 0.15;
    /** A bird's picture reaches this share of its span round its middle. */
    private static final double REACH = 0.85;
    private static final Color DUSK = new Color(0x141820);
    /** The shadow's darkest, at its middle: a soft patch, kept faint so it never reads as a hole. */
    private static final Color SHADOW = new Color(0, 0, 0, 41);
    private static final Color EMBER_GLOW = new Color(0xff7a2a);
    private static final Color EMBER_HOT = new Color(0xffd07a);
    private static final Color EMBER_DEEP = new Color(0xc8401c);
    private static final Color EMBER_CORE = new Color(0xfff4d8);

    /** Up, level, down, and gliding: seen from above a raised or lowered wing is shorter. */
    private enum Wing {
        UP(1),
        LEVEL(0),
        DOWN(-1),
        GLIDE(0.15);

        private final double beat;

        Wing(double beat) {
            this.beat = beat;
        }
    }

    /** One beat of the wings walks these poses. */
    private static final Wing[] BEAT = {Wing.UP, Wing.LEVEL, Wing.DOWN, Wing.LEVEL};

    /** How a flock looks and flies: its colour, its span in cells, its head, how fast it beats and circles. */
    private enum Flock {
        TERNS(new Color(0xe8f4f8), 0.24, 0.13, new Color(0x23272e), 3.2, 0.85, 1, false, false),
        EMBERS(new Color(0xff8a52), 0.19, 0.15, EMBER_CORE, 5.0, 1.35, 1, false, false),
        CROWS(new Color(0x7c8696), 0.26, 0.18, new Color(0x30343c), 2.4, 0.7, -1, true, false),
        EAGLES(new Color(0xd8b878), 0.38, 0.24, new Color(0xf4f0e6), 1.1, 0.45, 1, true, true);

        private final Color color;
        private final double span;
        private final double chord;
        private final Color head;
        private final double flapHz;
        private final double speed;
        private final int turn;
        private final boolean fingered;
        private final boolean glides;

        Flock(Color color, double span, double chord, Color head, double flapHz, double speed, int turn, boolean fingered,
              boolean glides) {
            this.color = color;
            this.span = span;
            this.chord = chord;
            this.head = head;
            this.flapHz = flapHz;
            this.speed = speed;
            this.turn = turn;
            this.fingered = fingered;
            this.glides = glides;
        }
    }

    /** {@code turned} holds the heading step and the size step. */
    private record BirdLook(FlockLook look, Wing wing, int turned, int scale) {
    }

    private record ShadowLook(int size, int scale) {
    }

    private FlockArt() {
    }

    /**
     * How many birds of {@code look} circle a tower of {@code tier}: few, since each is large, one more as it grows;
     * eagles one, two on a tower of the last tier.
     */
    static int birdCount(FlockLook look, int tier) {
        return switch (look) {
            case EAGLES -> tier >= WorkPose.TIERS - 1 ? 2 : 1;
            case CROWS -> 2 + (tier >= 2 ? 1 : 0) + (tier >= 3 ? 1 : 0);
            case TERNS, EMBERS -> 1 + (tier >= 2 ? 1 : 0) + (tier >= 3 ? 1 : 0);
        };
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
     * The birds circling an Aerie's top, wide and high, clear of the nest at its foot. Each keeps its own ring, height,
     * speed and wing beat, all from the seed, so two towers never fly alike; they come in one after another from far
     * and high once the tower is placed, and stay.
     */
    static void birds(Graphics2D g2, FlockDraw birds) {
        Flock flock = flockOf(birds.look());
        int scale = Math.max(1, Math.round(birds.cellPixels()));
        double seconds = birds.seconds();
        int seed = birds.seed();
        FlockPresence presence = new FlockPresence(birds.arrived());
        int count = birds.count();
        for (int i = 0; i < count; i++) {
            double in = presence.in(i, count);
            if (in <= 0) {
                continue;
            }
            double h1 = TowerLifeArt.hash(seed, i);
            double h2 = TowerLifeArt.hash(seed + 7L, i);
            double h3 = TowerLifeArt.hash(seed + 13L, i);
            double far = 1 - Easing.inOut(in);
            double wander = 1 + BIRD_WANDER * Math.sin(seconds * (0.25 + 0.2 * h1) + h3 * 6.28);
            double ring = (0.70 + 0.25 * h1) * wander * (1 + BIRD_COME_FROM * far) * scale;
            int turn = flock.fingered && !flock.glides && i % 3 == 2 ? -flock.turn : flock.turn;
            double a = turn * seconds * flock.speed * (0.8 + 0.4 * h2) + h3 * 2 * Math.PI + i * 2 * Math.PI / count;
            double rise = 0.55 + 0.35 * h2 + 0.03 * Math.sin(seconds * 0.9 + i * 2.1) + BIRD_COME_HIGH * far;
            double ground = Math.sin(a) * ring * TowerLifeArt.ORBIT_SQUASH;
            float x = (float) (birds.centerX() + Math.cos(a) * ring + birds.wind() * WIND_DRIFT * rise * scale);
            float y = (float) (birds.centerY() + ground - TowerAnchors.LIFT * rise * scale);
            int heading = far > 0 ? stepOf(turnToward(along(a, turn), inward(a), 0.6 * far)) : alongStep(a, turn);
            Wing wing = wingAt(flock, seconds, i, h1);
            if (wing != Wing.GLIDE) {
                heading = bentByWind(heading, birds.wind());
            }
            int size = Math.clamp(Math.round((float) ((Math.sin(a) + 1) / 2 * (SIZE_STEPS - 1))), 0, SIZE_STEPS - 1);
            float alpha = (float) Math.min(1, in * 4);
            shadow(g2, x, (float) (birds.centerY() + ground), flock, size, scale, alpha);
            bird(g2, birds.look(), flock, x, y, heading, wing, size, scale, alpha);
        }
    }

    /**
     * A beating bird's heading {@code step} bent one step toward where a strong gust blows ({@code wind} -1 west, 1
     * east), as it crabs into it or is carried with it; a bird already flying with or against it keeps its heading.
     */
    private static int bentByWind(int step, float wind) {
        if (Math.abs(wind) < WIND_BENDS) {
            return step;
        }
        int toward = wind > 0 ? 0 : HEADINGS / 2;
        int off = Math.floorMod(toward - step + HEADINGS / 2, HEADINGS) - HEADINGS / 2;
        return off == 0 || Math.abs(off) == HEADINGS / 2 ? step : Math.floorMod(step + Integer.signum(off), HEADINGS);
    }

    /** The pose of bird {@code i}'s wings: beating, or for a flock that glides mostly spread. */
    private static Wing wingAt(Flock flock, double seconds, int i, double h1) {
        if (flock.glides && Math.sin(seconds * 0.8 + i * 1.9) < 0.55) {
            return Wing.GLIDE;
        }
        double beats = flock.flapHz * seconds + h1;
        return BEAT[(int) Math.floorMod((long) Math.floor(beats * BEAT.length), BEAT.length)];
    }

    /** The heading of a bird circling {@code turn}-wise at {@code a} round its ring, along the squashed ring. */
    private static double along(double a, int turn) {
        return Math.atan2(turn * Math.cos(a) * TowerLifeArt.ORBIT_SQUASH, -turn * Math.sin(a));
    }

    /** The heading toward the ring's middle from {@code a} round it. */
    private static double inward(double a) {
        return Math.atan2(-Math.sin(a) * TowerLifeArt.ORBIT_SQUASH, -Math.cos(a));
    }

    private static int stepOf(double heading) {
        return Math.floorMod((int) Math.round(heading / (2 * Math.PI) * HEADINGS), HEADINGS);
    }

    /** {@link #along} as a heading step, read from a table: a settled flock asks it for every bird every frame. */
    private static int alongStep(double a, int turn) {
        int bin = Math.floorMod((int) Math.floor(a / (2 * Math.PI) * RING_BINS), RING_BINS);
        return ALONG_STEPS[turn > 0 ? 0 : 1][bin];
    }

    private static int[][] alongSteps() {
        int[][] steps = new int[2][RING_BINS];
        for (int bin = 0; bin < RING_BINS; bin++) {
            double a = (bin + 0.5) * 2 * Math.PI / RING_BINS;
            steps[0][bin] = stepOf(along(a, 1));
            steps[1][bin] = stepOf(along(a, -1));
        }
        return steps;
    }

    /** {@code from} turned {@code share} of the short way toward {@code to}. */
    private static double turnToward(double from, double to, double share) {
        double d = Math.atan2(Math.sin(to - from), Math.cos(to - from));
        return from + d * share;
    }

    private static double spanOf(Flock flock, int size, int scale) {
        return flock.span * scale * (1 - NEAR_SWING + 2 * NEAR_SWING * size / (SIZE_STEPS - 1));
    }

    private static void shadow(Graphics2D g2, float x, float y, Flock flock, int size, int scale, float alpha) {
        double r = spanOf(flock, size, scale) * 0.35;
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, new ShadowLook((int) Math.round(r * 8), scale), x, y, r * 1.6, g -> {
            float[] stops = {0f, 1f};
            Color[] tones = {SHADOW, new Color(0, 0, 0, 0)};
            g.setPaint(new RadialGradientPaint(0f, 0f, (float) (r * 1.4), stops, tones));
            g.scale(1, 0.4);
            g.fill(new Ellipse2D.Double(-r * 1.4, -r * 1.4, r * 2.8, r * 2.8));
        });
        g2.setComposite(composite);
    }

    private static void bird(Graphics2D g2, FlockLook look, Flock flock, float x, float y, int step, Wing wing,
                             int size, int scale, float alpha) {
        double span = spanOf(flock, size, scale);
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, new BirdLook(look, wing, step * SIZE_STEPS + size, scale), x, y, span * REACH, g -> {
            g.rotate(step * 2 * Math.PI / HEADINGS);
            draw(g, flock, wing.beat, span);
        });
        g2.setComposite(composite);
    }

    /** One bird along {@code +x}, {@code s} pixels across, its wings at {@code beat} (1 up, 0 level, -1 down). */
    private static void draw(Graphics2D g, Flock flock, double beat, double s) {
        Color dark = BeingPainter.mix(flock.color, DUSK, 0.42);
        if (flock == Flock.EMBERS) {
            TowerLifeArt.glow(g, -0.1 * s, 0, 0.7 * s, EMBER_GLOW, 0.55);
            for (int i = 1; i <= 3; i++) {
                g.setColor(TowerLifeArt.faded(BeingPainter.mix(EMBER_HOT, EMBER_DEEP, i / 3.0), 1 - 0.25 * i));
                double r = s * (0.05 - 0.01 * i);
                g.fill(new Ellipse2D.Double(-0.3 * s - 0.17 * s * i - r, Math.sin(i * 2.1) * 0.05 * s - r, r * 2, r * 2));
            }
        }
        double chord = s * flock.chord;
        double reach = s / 2 * (1 - 0.38 * Math.abs(beat));
        double sweep = s * (0.05 + 0.13 * beat);
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double wing = new Path2D.Double();
            wing.moveTo(0.08 * s, side * 0.035 * s);
            wing.quadTo(0.07 * s, side * reach * 0.55, -sweep, side * reach);
            wing.quadTo(-sweep * 0.4 - chord * 0.95, side * reach * 0.5, -0.06 * s - chord * 0.35, side * 0.035 * s);
            wing.closePath();
            Area trailing = new Area(wing);
            trailing.subtract(new Area(AffineTransform.getTranslateInstance(chord * 0.42, 0).createTransformedShape(wing)));
            g.setColor(flock.color);
            g.fill(wing);
            g.setColor(dark);
            g.fill(trailing);
            if (flock.fingered) {
                g.setStroke(new BasicStroke((float) (0.035 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int f = 0; f < 3; f++) {
                    double fx = -sweep - f * 0.035 * s;
                    double fy = side * (reach - f * 0.03 * s);
                    g.draw(new Line2D.Double(fx, fy, fx - 0.04 * s, fy + side * (0.035 - 0.015 * f) * s));
                }
            }
        }
        g.setColor(dark);
        g.fill(tail(flock, s));
        g.setColor(flock == Flock.EMBERS ? EMBER_HOT : BeingPainter.mix(flock.color, Color.WHITE, 0.12));
        g.fill(new Ellipse2D.Double(-0.2 * s, -0.05 * s, 0.38 * s, 0.1 * s));
        g.setColor(flock.head);
        g.fill(new Ellipse2D.Double(0.15 * s, -0.05 * s, 0.1 * s, 0.1 * s));
    }

    /** A tern's forked tail, an eagle's fan, a crow's wedge, an ember's spike. */
    private static Path2D tail(Flock flock, double s) {
        Path2D.Double tail = new Path2D.Double();
        switch (flock) {
            case TERNS -> {
                tail.moveTo(-0.15 * s, -0.035 * s);
                tail.lineTo(-0.4 * s, -0.1 * s);
                tail.lineTo(-0.27 * s, 0);
                tail.lineTo(-0.4 * s, 0.1 * s);
                tail.lineTo(-0.15 * s, 0.035 * s);
            }
            case EAGLES -> {
                tail.moveTo(-0.15 * s, -0.05 * s);
                tail.lineTo(-0.34 * s, -0.1 * s);
                tail.quadTo(-0.38 * s, 0, -0.34 * s, 0.1 * s);
                tail.lineTo(-0.15 * s, 0.05 * s);
            }
            case CROWS -> {
                tail.moveTo(-0.15 * s, -0.04 * s);
                tail.lineTo(-0.33 * s, -0.07 * s);
                tail.quadTo(-0.36 * s, 0, -0.33 * s, 0.07 * s);
                tail.lineTo(-0.15 * s, 0.04 * s);
            }
            case EMBERS -> {
                tail.moveTo(-0.15 * s, -0.03 * s);
                tail.lineTo(-0.3 * s, 0);
                tail.lineTo(-0.15 * s, 0.03 * s);
            }
        }
        tail.closePath();
        return tail;
    }
}
