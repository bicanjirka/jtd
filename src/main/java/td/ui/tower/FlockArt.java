package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.Easing;
import td.ui.paint.Stamps;
import td.ui.render.EagleFlightDraw;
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
    /**
     * A spell's eagles: their span over their enemy, in cells, kept in steps of {@link #SPAN_STEP}; how high they fly
     * and hold it, and how far apart, in cells; how far each turns out from their heading as they carry, in radians.
     */
    private static final double CARRY_SPAN = 0.7;
    private static final double SPAN_STEP = 0.05;
    private static final double SPELL_RISE = 2.1;
    private static final double SPELL_APART = 0.75;
    private static final double CARRY_SPLAY = 0.45;
    /** How fast they beat their wings, how far, and in how many kept poses from up to down. */
    private static final double SPELL_FLAP_HZ = 2.4;
    private static final double SPELL_BEAT = 0.65;
    private static final int BEAT_STEPS = 6;
    /** Their talons: how thick, and the top of what they carry, in cells over the ground. */
    private static final double TALON_CELLS = 0.08;
    private static final double CARRIED_TOP = 1.55;
    /** Birds come down one after another: the last starts this share of the way later than the first. */
    private static final double PERCH_STAGGER = 0.6;
    /**
     * A bird coming down spreads its wings to glide this far into its landing, and turns to its perch this fast; from
     * {@link #LANDING_FOLD} on it raises its wings to fold them and fades into the bird sitting there.
     */
    private static final double LANDING_GLIDE = 0.6;
    private static final double LANDING_FOLD = 0.8;
    private static final double LANDING_TURN = 3;
    /** A sitting bird is this share of its span tall; an eagle, which glides, a smaller share. */
    private static final double SITTING = 1.0;
    private static final double SITTING_LARGE = 0.8;
    /** How far a sitting bird leans out over its perch, in radians, and how thick its dark edge is, a share of its height. */
    private static final double SITTING_LEAN = 0.3;
    private static final double SITTING_EDGE = 0.1;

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
        CROWS(new Color(0x586070), 0.26, 0.18, new Color(0x30343c), 2.4, 0.7, -1, true, false),
        EAGLES(new Color(0xb8843e), 0.38, 0.24, new Color(0xf4f0e6), 1.1, 0.45, 1, true, true);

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

    private record SpellEagleLook(int pose, int step, int spanSteps, int scale) {
    }

    private record SittingLook(FlockLook look, boolean right, boolean upright, int scale) {
    }

    private FlockArt() {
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
            float shade = (float) (birds.centerY() + ground);
            double settle = Math.clamp(birds.perched() * (1 + PERCH_STAGGER) - PERCH_STAGGER * h2, 0, 1);
            if (settle > 0 && i < birds.perches().size()) {
                FlockDraw.Perch perch = birds.perches().get(i);
                float px = perch.x();
                float py = perch.y();
                float floor = perch.floor();
                if (settle >= 1) {
                    sitting(g2, birds.look(), flock, px, py, perch.right(), i % 2 == 1, scale, alpha);
                    continue;
                }
                double e = Easing.inOut(settle);
                double flying = far > 0 ? turnToward(along(a, turn), inward(a), 0.6 * far) : along(a, turn);
                float middle = (float) (py - sittingHeight(flock, scale) / 2);
                double toward = Math.atan2(middle - y, px - x);
                heading = stepOf(turnToward(flying, toward, Math.min(1, settle * LANDING_TURN)));
                x = (float) (x + (px - x) * e);
                y = (float) (y + (middle - y) * e);
                shade = (float) (shade + (floor - shade) * e);
                wing = settle > LANDING_GLIDE ? Wing.GLIDE : wing;
                if (settle > LANDING_FOLD) {
                    float folded = (float) ((settle - LANDING_FOLD) / (1 - LANDING_FOLD));
                    sitting(g2, birds.look(), flock, px, py, perch.right(), i % 2 == 1, scale, alpha * folded);
                    alpha *= 1 - folded;
                    wing = Wing.UP;
                }
            }
            shadow(g2, x, shade, flock, size, scale, alpha);
            bird(g2, birds.look(), flock, x, y, heading, wing, size, scale, alpha);
        }
    }

    /**
     * A spell's two eagles side by side, growing from the flock's size to their size over their enemy and back: they
     * fly along their heading, and carrying they splay apart over their enemy, talons down to its top, so that it hangs
     * between them; their wings beat through every pose between up and down, so a beat never strobes.
     */
    static void eagles(Graphics2D g2, EagleFlightDraw eagles) {
        Flock flock = Flock.EAGLES;
        int scale = Math.max(1, Math.round(eagles.cellPixels()));
        double spanCells = flock.span + (CARRY_SPAN - flock.span) * Math.clamp(eagles.grown(), 0f, 1f);
        int spanSteps = (int) Math.round(spanCells / SPAN_STEP);
        double span = spanSteps * SPAN_STEP * scale;
        double heading = eagles.heading();
        double grown = Math.clamp(eagles.grown(), 0f, 1f);
        // From their perches, side by side across the board at their height, out to where they fly abreast of their
        // heading, high, and back: they leave from and settle onto their own perches, never across the spire.
        double rise = eagles.homeRise() + (SPELL_RISE * scale * TowerAnchors.LIFT - eagles.homeRise()) * grown;
        double apart = SPELL_APART / 2 * scale + span * 0.35;
        double sideX = eagles.homeApart() + (-Math.sin(heading) * apart - eagles.homeApart()) * grown;
        double sideY = Math.cos(heading) * apart * grown;
        double beats = SPELL_FLAP_HZ * eagles.seconds();
        for (int side = -1; side <= 1; side += 2) {
            float x = (float) (eagles.x() + side * sideX);
            float ground = (float) (eagles.y() + side * sideY * TowerLifeArt.ORBIT_SQUASH);
            float y = (float) (ground - rise);
            shadow(g2, x, ground, flock, SIZE_STEPS - 1, scale, 1f);
            if (eagles.carrying()) {
                g2.setColor(BeingPainter.mix(flock.color, DUSK, 0.6));
                g2.setStroke(new BasicStroke((float) (TALON_CELLS * scale), BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                double top = eagles.y() - CARRIED_TOP * scale * TowerAnchors.LIFT;
                g2.draw(new Line2D.Double(x, y, eagles.x() + side * 0.1 * scale, top));
            }
            int step = stepOf(heading + (eagles.carrying() ? side * CARRY_SPLAY : 0));
            double wave = Math.sin(2 * Math.PI * (beats + (side > 0 ? 0.15 : 0)));
            int pose = (int) Math.round((wave + 1) / 2 * BEAT_STEPS);
            double beat = (pose * 2.0 / BEAT_STEPS - 1) * SPELL_BEAT;
            Stamps.paint(g2, new SpellEagleLook(pose, step, spanSteps, scale), x, y, span * REACH, g -> {
                g.rotate(step * 2 * Math.PI / HEADINGS);
                draw(g, flock, beat, span);
            });
        }
    }

    /**
     * A bird sitting with its wings folded, seen from the side and facing out, {@code right} or left, its feet at
     * ({@code x}, {@code y}).
     */
    private static void sitting(Graphics2D g2, FlockLook look, Flock flock, float x, float y, boolean right,
            boolean upright, int scale, float alpha) {
        double s = sittingHeight(flock, scale);
        Composite composite = g2.getComposite();
        if (alpha < 1f) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        }
        Stamps.paint(g2, new SittingLook(look, right, upright, scale), x, y, s, g -> {
            if (!right) {
                g.scale(-1, 1);
            }
            // Two birds side by side, one leaning out and one upright, so that a pair is never a mirrored ornament.
            g.rotate(upright ? 0 : SITTING_LEAN);
            drawSitting(g, flock, s);
        });
        g2.setComposite(composite);
    }

    /** How tall a bird of {@code flock} sits, in pixels. */
    private static double sittingHeight(Flock flock, int scale) {
        return flock.span * scale * (flock.glides ? SITTING_LARGE : SITTING);
    }

    /**
     * A sitting bird facing {@code +x}, {@code s} pixels tall,
 its feet at the origin: upright, its breast in its colour,
     * its folded wing and tail dark down its back, its head over its breast.
     */
    private static void drawSitting(Graphics2D g, Flock flock, double s) {
        Color dark = BeingPainter.mix(flock.color, DUSK, 0.42);
        Color body = flock == Flock.EMBERS ? EMBER_HOT : flock.color;
        Path2D.Double breast = new Path2D.Double();
        breast.moveTo(0.02 * s, 0);
        breast.curveTo(0.26 * s, -0.08 * s, 0.26 * s, -0.5 * s, 0.1 * s, -0.66 * s);
        breast.lineTo(-0.12 * s, -0.56 * s);
        breast.curveTo(-0.2 * s, -0.36 * s, -0.18 * s, -0.12 * s, 0.02 * s, 0);
        breast.closePath();
        // The tail sticks out past the perch, down and back: what makes the outline a bird's and no lobe or bean.
        Path2D.Double back = new Path2D.Double();
        back.moveTo(-0.08 * s, -0.6 * s);
        back.curveTo(-0.22 * s, -0.4 * s, -0.26 * s, -0.16 * s, -0.42 * s, 0.22 * s);
        back.lineTo(-0.3 * s, 0.24 * s);
        back.curveTo(-0.06 * s, -0.12 * s, 0.04 * s, -0.36 * s, 0.06 * s, -0.5 * s);
        back.closePath();
        double r = 0.14 * s;
        double hx = 0.1 * s;
        double hy = -0.72 * s;
        Path2D.Double beak = new Path2D.Double();
        beak.moveTo(hx + r * 0.6, hy - r * 0.35);
        beak.lineTo(hx + r * (flock.fingered ? 1.8 : 2.3), hy + r * 0.1);
        beak.lineTo(hx + r * 0.6, hy + r * 0.4);
        beak.closePath();
        Ellipse2D.Double head = new Ellipse2D.Double(hx - r, hy - r, 2 * r, 2 * r);
        // A dark edge round the whole bird parts it from whatever it sits on, pale marble or dark horn alike.
        g.setColor(DUSK);
        g.setStroke(new BasicStroke((float) Math.max(1, SITTING_EDGE * s), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.draw(breast);
        g.draw(back);
        g.draw(beak);
        g.draw(head);
        g.setColor(body);
        g.fill(breast);
        g.setColor(dark);
        g.fill(back);
        g.setColor(flock == Flock.CROWS ? DUSK : WorkFooting.GOLD);
        g.fill(beak);
        g.setColor(flock.head);
        g.fill(head);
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
