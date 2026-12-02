package td.ui.tower;

import td.ui.paint.Tones;
import td.ui.render.LoadedShell;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * A shell seen from above, the drawing the magazine's pane and a shell carried into a Mortar's bore share: each kind its
 * own top, and a Normal's band in the payload it carries. It is drawn in cells, a pen that puts {@code pixels} device
 * pixels to a cell; a shell's body stands a little up, its side swept, its top lit along its top-left edge.
 */
final class ShellTops {

    /** How far round, in cells, the drawing's shell is: the size every placed shell scales from. */
    static final double BORE_SHELL = 0.034;

    private static final double LIFT = TowerAnchors.LIFT;
    /** The lit rim along a body's top-left edge, in cells. */
    private static final double RIM = 0.024;
    private static final double BODY_HEIGHT = 0.02;
    private static final double BAND_HEIGHT = 0.03;

    private ShellTops() {
    }

    /** A shell of {@code kind} on its own, {@code r} across, lying at the origin. */
    static void paint(Graphics2D g, LoadedShell kind, double r, double pixels) {
        double top = BODY_HEIGHT;
        switch (kind) {
            case NORMAL -> {
                body(g, circ(0, 0, r), tones(0x7b8496), pixels);
                flat(g, circ(-r * 0.3, -r * 0.3, r * 0.3), top, new Color(0xc4cad6));
            }
            case HEAVY -> {
                body(g, circ(0, 0, r * 1.25), tones(0x7b8496), pixels);
                flat(g, box(0, 0, r * 2.3, r * 0.5), top, new Color(0xf2d28a));
            }
            case NUKE -> {
                glow(g, r * 3.2, alpha(new Color(0xc8f04a), 0.7));
                body(g, circ(0, 0, r * 1.5), tones(0xe8e8dc), pixels);
                flat(g, ngon(3, r * 0.9, -90), top, new Color(0x2a2a20));
            }
            case NAPALM -> {
                body(g, circ(0, 0, r), tones(0xff7a2a), pixels);
                flat(g, circ(-r * 0.2, -r * 0.2, r * 0.4), top, new Color(0xffd34d));
            }
            case TAR -> {
                body(g, circ(0, 0, r), new Tones(new Color(0x4b3c5a), new Color(0x241d2a), new Color(0x6a5a80)), pixels);
                flat(g, circ(-r * 0.3, -r * 0.35, r * 0.28), top, new Color(0xf0eaff));
            }
            case CRYO -> {
                body(g, circ(0, 0, r), tones(0xaae6ff), pixels);
                flat(g, star(r * 0.7, r * 0.2, 0), top, Color.WHITE);
            }
            case FLARE -> {
                glow(g, r * 2.4, alpha(new Color(0xfff2a8), 0.8));
                flat(g, star(r * 1.2, r * 0.32, 45), top, new Color(0xfffbe0));
            }
        }
    }

    /** A band in {@code payload}'s colour round a standard shell {@code r} round, marking the share of it it carries. */
    static void paintBand(Graphics2D g, LoadedShell payload, double r) {
        Color fill = switch (payload) {
            case NORMAL -> new Color(0xc4cad6);
            case HEAVY -> new Color(0xf2d28a);
            case NUKE -> new Color(0xc8f04a);
            case NAPALM -> new Color(0xff7a2a);
            case TAR -> new Color(0x8a76aa);
            case CRYO -> new Color(0xaae6ff);
            case FLARE -> new Color(0xfff2a8);
        };
        flat(g, box(0, r * 0.15, r * 1.8, r * 0.6), BAND_HEIGHT, fill);
    }

    /** A body standing on the ground: its side swept up a half pixel at a time, its top lit, then its tone inside. */
    private static void body(Graphics2D g, Shape shape, Tones tones, double pixels) {
        double top = -LIFT * BODY_HEIGHT;
        int steps = Math.max(1, (int) Math.ceil(Math.abs(top) * pixels / 0.5));
        g.setColor(tones.shade());
        for (int i = 0; i <= steps; i++) {
            g.fill(moved(shape, 0, top * i / steps));
        }
        Shape lid = moved(shape, 0, top);
        g.setColor(tones.highlight());
        g.fill(lid);
        Shape clip = g.getClip();
        g.clip(lid);
        g.setColor(tones.body());
        g.fill(moved(lid, RIM, RIM));
        g.setClip(clip);
    }

    private static void flat(Graphics2D g, Shape shape, double z, Color color) {
        g.setColor(color);
        g.fill(moved(shape, 0, -LIFT * z));
    }

    /** A soft light round the origin that fades out from its centre. */
    private static void glow(Graphics2D g, double r, Color color) {
        g.setPaint(new RadialGradientPaint(0f, 0f, (float) r, new float[] {0f, 1f},
                new Color[] {color, new Color(color.getRed(), color.getGreen(), color.getBlue(), 0)}));
        g.fill(circ(0, 0, r));
    }

    private static Color alpha(Color c, double share) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.round(share * 255));
    }

    private static Tones tones(int rgb) {
        return Tones.of(new Color(rgb));
    }

    private static Shape circ(double x, double y, double r) {
        return new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
    }

    private static Shape box(double x, double y, double w, double h) {
        return new Rectangle2D.Double(x - w / 2, y - h / 2, w, h);
    }

    /** A regular polygon round the origin, its first corner at {@code deg} (0 is east, -90 north). */
    private static Shape ngon(int n, double r, double deg) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(deg + 360.0 * i / n);
            if (i == 0) {
                p.moveTo(Math.cos(a) * r, Math.sin(a) * r);
            } else {
                p.lineTo(Math.cos(a) * r, Math.sin(a) * r);
            }
        }
        p.closePath();
        return p;
    }

    /** A four-point star round the origin. */
    private static Shape star(double outer, double inner, double deg) {
        int points = 4;
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < points * 2; i++) {
            double a = Math.toRadians(deg + 180.0 * i / points);
            double r = i % 2 == 0 ? outer : inner;
            if (i == 0) {
                p.moveTo(Math.cos(a) * r, Math.sin(a) * r);
            } else {
                p.lineTo(Math.cos(a) * r, Math.sin(a) * r);
            }
        }
        p.closePath();
        return p;
    }

    private static Shape moved(Shape shape, double dx, double dy) {
        return AffineTransform.getTranslateInstance(dx, dy).createTransformedShape(shape);
    }
}
