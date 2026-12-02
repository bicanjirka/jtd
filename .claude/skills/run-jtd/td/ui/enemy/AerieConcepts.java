package td.ui.enemy;

import td.ui.being.*;
import td.ui.enemy.TowerConcepts.Works;
import td.ui.paint.SceneLight;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the Aerie's birds and its nest. The birds are seen from above and drawn flat, turned along their
 * heading as today's are, but painted: wings of two flat tones, a body, a head and a tail of their kind, a soft shadow
 * on the ground far below. The nest was drawn three ways, none of them a ring of missiles circling the top; the owner
 * chose the eggs, which belong to the tower revamp. Lab code.
 */
final class AerieConcepts {

    /** How much a circle round a tower's top is squashed on screen, as today's flock flies. */
    private static final double SQUASH = 0.5;

    /** A flock: its colour, its span in cells, how fast it circles and which way. */
    enum Flock {
        TERNS(new Color(0xe8f4f8), 0.24, 0.8, 1),
        EMBERS(new Color(0xff8a52), 0.19, 1.0, 1),
        CROWS(new Color(0x7c8696), 0.26, 0.7, -1),
        EAGLES(new Color(0xd8b878), 0.38, 0.45, 1);

        final Color color;
        final double span;
        final double speed;
        final int turn;

        Flock(Color color, double span, double speed, int turn) {
            this.color = color;
            this.span = span;
            this.speed = speed;
            this.turn = turn;
        }

        /**
         * How many circle a tower of {@code tier}: one fewer than today's, since each is larger, still one more as it
         * grows; eagles fly only over the White tower, a Tier IV look, one then two.
         */
        int count(int tier) {
            return switch (this) {
                case EAGLES -> tier >= 4 ? 2 : 1;
                case CROWS -> 2 + (tier >= 2 ? 1 : 0) + (tier >= 3 ? 1 : 0);
                default -> 1 + (tier >= 2 ? 1 : 0) + (tier >= 3 ? 1 : 0);
            };
        }
    }

    private AerieConcepts() {
    }

    // ------------------------------------------------------------------ birds

    /**
     * One bird of {@code flock} seen from above at ({@code x}, {@code y}), flying along {@code heading}, its wings at
     * {@code beat} (1 up, 0 level, -1 down; seen from above a raised or lowered wing is shorter), {@code span} pixels
     * across: two flat tones on the wings, the trailing feathers darker, no outline.
     */
    static void bird(Graphics2D g, Flock flock, double x, double y, double heading, double beat, double span, double a) {
        if (a <= 0.01) {
            return;
        }
        AffineTransform before = g.getTransform();
        g.translate(x, y);
        g.rotate(heading);
        double s = span;
        Color c = flock.color;
        Color dark = mix(c, new Color(0x141820), 0.42);
        if (flock == Flock.EMBERS) {
            EffectConcepts.glow(g, -0.1 * s, 0, 0.7 * s, EffectConcepts.FIRE, 0.55 * a);
            for (int i = 1; i <= 3; i++) {
                g.setColor(alpha(mix(EffectConcepts.FIRE_HOT, EffectConcepts.FIRE_DEEP, i / 3.0), a * (1 - 0.25 * i)));
                double r = s * (0.05 - 0.01 * i);
                g.fill(new Ellipse2D.Double(-0.3 * s - 0.17 * s * i - r, Math.sin(i * 2.1) * 0.05 * s - r, r * 2, r * 2));
            }
        }
        double chord = s * switch (flock) {
            case EAGLES -> 0.24;
            case CROWS -> 0.18;
            case EMBERS -> 0.15;
            default -> 0.13;
        };
        double reach = s / 2 * (1 - 0.38 * Math.abs(beat));
        double sweep = s * (0.05 + 0.13 * beat);
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double wing = new Path2D.Double();
            wing.moveTo(0.08 * s, side * 0.035 * s);
            wing.quadTo(0.07 * s, side * reach * 0.55, -sweep, side * reach);
            wing.quadTo(-sweep * 0.4 - chord * 0.95, side * reach * 0.5, -0.06 * s - chord * 0.35, side * 0.035 * s);
            wing.closePath();
            Area all = new Area(wing);
            Area band = new Area(wing);
            band.subtract(new Area(AffineTransform.getTranslateInstance(chord * 0.42, 0).createTransformedShape(wing)));
            g.setColor(alpha(c, a));
            g.fill(all);
            g.setColor(alpha(dark, a));
            g.fill(band);
            if (flock == Flock.CROWS || flock == Flock.EAGLES) {
                // fingered tips: the primaries spread
                g.setStroke(new BasicStroke((float) (0.035 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (int f = 0; f < 3; f++) {
                    double fx = -sweep - f * 0.035 * s;
                    double fy = side * (reach - f * 0.03 * s);
                    g.draw(new Line2D.Double(fx, fy, fx - 0.04 * s, fy + side * (0.035 - 0.015 * f) * s));
                }
            }
        }
        // the tail, by kind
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
        g.setColor(alpha(dark, a));
        g.fill(tail);
        // the body and the head: the head a tone of its own (a tern's black cap, an eagle's white head)
        Color body = flock == Flock.EMBERS ? EffectConcepts.FIRE_HOT : mix(c, Color.WHITE, 0.12);
        g.setColor(alpha(body, a));
        g.fill(new Ellipse2D.Double(-0.2 * s, -0.05 * s, 0.38 * s, 0.1 * s));
        Color head = switch (flock) {
            case TERNS -> new Color(0x23272e);
            case EAGLES -> new Color(0xf4f0e6);
            case EMBERS -> EffectConcepts.FIRE_CORE;
            case CROWS -> new Color(0x30343c);
        };
        g.setColor(alpha(head, a));
        g.fill(new Ellipse2D.Double(0.15 * s, -0.05 * s, 0.1 * s, 0.1 * s));
        g.setTransform(before);
    }

    /**
     * {@code n} birds of {@code flock} circling wide and high over a tower's top at ({@code x}, {@code topY}) on screen,
     * as today's do, each with its own ring, height and beat, and a soft shadow on the ground at {@code groundY}.
     */
    static void flock(Graphics2D g, Flock flock, int n, double x, double topY, double groundY, double cell, double t) {
        for (int i = 0; i < n; i++) {
            double h1 = hash(i * 3 + 1);
            double h2 = hash(i * 3 + 2);
            double h3 = hash(i * 3 + 3);
            double ring = (0.7 + 0.25 * h1) * cell;
            double ang = flock.turn * t * flock.speed * (0.8 + 0.4 * h2) + h3 * 2 * Math.PI + i * 2 * Math.PI / n;
            double rise = (0.55 + 0.35 * h2) * BeingPainter.LIFT * cell;
            double bx = x + Math.cos(ang) * ring;
            double ground = Math.sin(ang) * ring * SQUASH;
            double by = topY + ground - rise;
            double heading = Math.atan2(flock.turn * Math.cos(ang) * SQUASH, -flock.turn * Math.sin(ang));
            double beat = flock == Flock.EAGLES ? 0.15 : Math.sin(t * 6 * (0.8 + 0.4 * h1) + h3 * 6.28);
            double span = flock.span * cell * (0.85 + 0.15 * Math.sin(ang));
            g.setColor(new Color(0, 0, 0, 40));
            double sr = span * 0.35;
            g.fill(new Ellipse2D.Double(bx - sr, groundY + ground - sr * 0.4, sr * 2, sr * 0.8));
            bird(g, flock, bx, by, heading, beat, span, 1);
        }
    }

    private static double hash(int n) {
        double v = Math.sin(n * 127.1 + 11.7) * 43758.5453;
        return v - Math.floor(v);
    }

    // ------------------------------------------------------------------ the nest

    /** Three ways for the nest to show the missiles it holds, none circling. */
    enum Style {
        EGGS, DARTS, GEMS
    }

    static Color kind(String kind) {
        return switch (kind) {
            case "ruby" -> new Color(0xd8455c);
            case "shade" -> new Color(0x6a7088);
            default -> new Color(0x9fdcf2);
        };
    }

    /**
     * The nest of {@code style} on a tower whose spire rises from {@code base} to {@code tip} (heights in cells) on a
     * footing whose top is at {@code footing}: one place per slot in {@code slots} ("frost", "ruby", "shade"; "" empty),
     * {@code leaving} of the way through sending its first missile (0 none), each haloed when {@code ready}. Only the
     * places on the {@code far} side or the near side, so the tower can be painted between them.
     */
    static void nest(Graphics2D g, Style style, double cx, double cy, double cell, SceneLight light, double base, double tip,
            double footing, List<String> slots, double leaving, boolean ready, boolean far) {
        int n = slots.size();
        EffectConcepts.paint(g, cx, cy, cell, light, far ? 140 : 141, 1, w -> {
            if (style == Style.EGGS && !far) {
                // the nest: a ring of crystal twigs in the dark hollow round the spire's foot, seen from above as a ring;
                // painted over the tower, so the twigs the spire stands in front of are left out
                for (int i = 0; i < 16; i++) {
                    double a0 = i * Math.PI * 2 / 16;
                    double a1 = a0 + Math.PI * 2 / 16 * 1.35;
                    if (Math.sin(a0) < -0.3 && Math.abs(Math.cos(a0)) < 0.6) {
                        continue;
                    }
                    w.limb(Math.cos(a0) * 0.215, Math.sin(a0) * 0.215, footing + 0.012 + 0.008 * (i % 2), 0.014,
                            Math.cos(a1) * 0.205, Math.sin(a1) * 0.205, footing + 0.016, 0.011,
                            i % 2 == 0 ? new Color(0x7aa4bc) : new Color(0x46667e));
                }
            }
            for (int i = 0; i < n; i++) {
                String kind = slots.get(i);
                Color c = kind.isEmpty() ? new Color(0x1a2430) : kind(kind);
                double go = i == 0 ? leaving : 0;
                switch (style) {
                    case EGGS -> {
                        // all round the spire's foot, inside the ring
                        double ang = Math.toRadians(100 + 360.0 * i / n);
                        double x = Math.cos(ang) * 0.19;
                        double y = Math.sin(ang) * 0.19;
                        if (far) {
                            continue;
                        }
                        double z = footing + 0.01;
                        if (kind.isEmpty()) {
                            w.lamp(x, y, z, 0.04, new Color(0x0e1620));
                            break;
                        }
                        if (go > 0) {
                            // the egg splits and its missile leaves upward
                            w.limb(x - 0.025, y, z, 0.035 * (1 - go), x - 0.03, y, z + 0.04, 0.022 * (1 - go), mix(c, Color.WHITE, 0.3));
                            w.limb(x + 0.025, y, z, 0.035 * (1 - go), x + 0.03, y, z + 0.04, 0.022 * (1 - go), mix(c, Color.WHITE, 0.3));
                            ShotConcepts.missile(w, kind, x + Math.cos(ang) * go * 0.3, y, z + 0.15 + go * 0.45, Math.cos(ang), 0.2);
                            break;
                        }
                        w.limb(x, y, z, 0.055, x, y, z + 0.075, 0.036, mix(c, Color.WHITE, 0.15));
                        w.lamp(x - 0.02, y + 0.012, z + 0.08, 0.013, mix(c, Color.WHITE, 0.8));
                        if (ready) {
                            w.halo(x, y, z + 0.04, 0.12, c, 0.9);
                        }
                    }
                    case DARTS -> {
                        // buds on the spire's own sides, staggered up it, leaning out
                        double f = 0.3 + 0.36 * i / Math.max(1, n - 1);
                        double ang = Math.toRadians(new double[] {160, 20, 95, 200}[i % 4]);
                        double r = 0.11 * (1 - f) + 0.025;
                        double x = Math.cos(ang) * r;
                        double y = Math.sin(ang) * r;
                        if ((y < 0) != far) {
                            continue;
                        }
                        double z = base + (tip - base) * f;
                        if (kind.isEmpty()) {
                            w.lamp(x, y, z, 0.02, new Color(0x0e1620));
                            break;
                        }
                        double up = go * 0.4;
                        w.shard(x + Math.cos(ang) * go * 0.15, y, z + up, 0.2, 0.035, 0.55 + go, ang, c, 2);
                        if (ready || go > 0) {
                            w.halo(x, y, z + 0.1 + up, 0.12, c, ready ? 0.9 : 0.5);
                        }
                    }
                    case GEMS -> {
                        double ang = Math.toRadians(160 - 140.0 * i / Math.max(1, n - 1));
                        double x = Math.cos(ang) * 0.245;
                        double y = Math.sin(ang) * 0.245;
                        if ((y < 0) != far) {
                            continue;
                        }
                        if (kind.isEmpty() || go > 0) {
                            w.lamp(x, y, footing + 0.004, 0.032, new Color(0x0e1620));
                            break;
                        }
                        w.lamp(x, y, footing + 0.004, 0.036, new Color(0x0e1620));
                        w.stone(x, y, footing + 0.02, 0.03, mix(c, Color.WHITE, 0.1));
                        w.lamp(x - 0.01, y - 0.004, footing + 0.045, 0.01, mix(c, Color.WHITE, 0.85));
                        w.halo(x, y, footing + 0.02, ready ? 0.1 : 0.05, c, ready ? 0.9 : 0.4);
                    }
                }
            }
            if (style == Style.GEMS && !far && leaving > 0) {
                // a missile springs from the tip as its gem goes dark
                ShotConcepts.missile(w, slots.get(0), 0.05 + leaving * 0.25, 0, tip + 0.05 + leaving * 0.3, 1, 0);
            }
        });
    }
}
