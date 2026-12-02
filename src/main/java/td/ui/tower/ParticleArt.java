package td.ui.tower;

import td.ui.paint.Easing;
import td.ui.paint.Stamps;
import td.ui.paint.Tones;
import td.ui.render.BlastDraw;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The pieces that fire, smoke, ice and tar are drawn with, for a blast, a payload's ground and a spell alike: puffs and
 * banks of cloud lit from the top left, flames, shards, glints, gobs, rings, and the ramps their colours run through.
 * Each is a function of what it is given; nothing is stored.
 */
final class ParticleArt {

    /** A puff's shade, body and highlight discs, offset so the light falls from the top left. */
    private static final double PUFF_SHADE_DROP = 0.16;
    private static final double PUFF_LIT_SHIFT = 0.08;

    static final Color WHITE_HOT = new Color(0xfffaea);
    static final Color YELLOW_FIRE = new Color(0xffd24a);
    static final Color ORANGE_FIRE = new Color(0xff8a2a);
    static final Color RED_FIRE = new Color(0xe2402a);
    static final Tones TAR = new Tones(new Color(0x2a2134), new Color(0x54436a), new Color(0x9a86c2));
    static final Tones ICE = Tones.of(new Color(170, 225, 255));
    static final Color SCORCH = new Color(0x120c08);
    static final Color SHOCK = new Color(0xfffbe8);
    private static final Color TAR_GLINT = new Color(0xf0eaff);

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

    /** One ball of fire or smoke: its centre on screen, and how near it is (the nearer, the later it is painted). */
    record Puff(double x, double y, double r, Color color, double alpha, double depth) {

        /** A puff as near as its centre is low on the screen. */
        Puff(double x, double y, double r, Color color, double alpha) {
            this(x, y, r, color, alpha, y);
        }
    }

    /** A ball of fire or smoke standing in the air: its shade side down the screen, its lit rim up and to the left. */
    static void puff(Graphics2D g2, Puff p) {
        if (p.r() <= 0.3 || p.alpha() <= 0) {
            return;
        }
        Tones tones = Tones.of(p.color());
        double r = stepped(p.r());
        Composite composite = fading(g2, p.alpha());
        Stamps.paint(g2, new PuffLook(r, p.color().getRGB()), (float) p.x(), (float) p.y(), r * 1.3, g -> {
            g.setColor(tones.shade());
            g.fill(disc(r * PUFF_LIT_SHIFT, r * PUFF_SHADE_DROP, r));
            g.setColor(tones.highlight());
            g.fill(disc(-r * PUFF_LIT_SHIFT * 0.5, -r * PUFF_LIT_SHIFT, r * 0.94));
            g.setColor(p.color());
            g.fill(disc(r * PUFF_LIT_SHIFT * 0.5, r * PUFF_LIT_SHIFT * 0.4, r * 0.86));
        });
        g2.setComposite(composite);
    }

    /**
     * Sets {@code g2} to paint at {@code alpha} (set, not multiplied), and returns the composite to put back: how strong
     * a kept picture shows is the composite's, never part of its key.
     */
    private static Composite fading(Graphics2D g2, double alpha) {
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.clamp(alpha, 0, 1)));
        return composite;
    }

    /** Puffs back to front. */
    static void puffs(Graphics2D g2, List<Puff> puffs) {
        puffs.sort(Comparator.comparingDouble(Puff::depth));
        for (Puff p : puffs) {
            puff(g2, p);
        }
    }

    /** A flame standing on {@code baseY}: round at its foot, drawn up to a point {@code height} above it. */
    private static Shape tongue(double x, double baseY, double width, double height) {
        Path2D.Double t = new Path2D.Double();
        t.moveTo(x, baseY - height);
        t.curveTo(x + width * 0.25, baseY - height * 0.6, x + width, baseY - height * 0.35, x + width * 0.75,
                baseY - width * 0.1);
        t.quadTo(x, baseY + width * 0.55, x - width * 0.75, baseY - width * 0.1);
        t.curveTo(x - width, baseY - height * 0.35, x - width * 0.25, baseY - height * 0.6, x, baseY - height);
        t.closePath();
        return t;
    }

    /** A three-layer flame standing on the ground: red outside, orange, a yellow heart. */
    static void flame(Graphics2D g2, double x, double baseY, double width, double height, double alpha) {
        if (height <= 0.5 || alpha <= 0) {
            return;
        }
        double w = stepped(width);
        double h = stepped(height);
        Composite composite = fading(g2, alpha);
        Stamps.paint(g2, new FlameLook(w, h), (float) x, (float) baseY, Math.max(w, h) * 1.2, g -> {
            g.setColor(faded(RED_FIRE, 0.9));
            g.fill(tongue(0, 0, w, h));
            g.setColor(ORANGE_FIRE);
            g.fill(tongue(0, 0, w * 0.68, h * 0.74));
            g.setColor(YELLOW_FIRE);
            g.fill(tongue(0, w * 0.05, w * 0.38, h * 0.45));
        });
        g2.setComposite(composite);
    }

    // Flames and puffs flicker every frame; their sizes come in steps, so their pictures are kept.
    private static final double SIZE_STEPS = 2;

    private record FlameLook(double width, double height) {
    }

    private record PuffLook(double r, int rgb) {
    }

    private static double stepped(double size) {
        return Math.round(size * SIZE_STEPS) / SIZE_STEPS;
    }

    /** A shard of ice standing on {@code x, y}: its left face lit, its right in shade. */
    static void shard(Graphics2D g2, double x, double y, double width, double height, double lean, double alpha) {
        if (height <= 0.5 || alpha <= 0) {
            return;
        }
        double tipX = x + lean * height;
        double tipY = y - height;
        Path2D.Double left = new Path2D.Double();
        left.moveTo(tipX, tipY);
        left.lineTo(x, y + width * 0.35);
        left.lineTo(x - width, y - width * 0.2);
        left.closePath();
        Path2D.Double right = new Path2D.Double();
        right.moveTo(tipX, tipY);
        right.lineTo(x + width, y - width * 0.15);
        right.lineTo(x, y + width * 0.35);
        right.closePath();
        Path2D.Double spine = new Path2D.Double();
        spine.moveTo(tipX, tipY);
        spine.lineTo(x + width * 0.35, y);
        spine.lineTo(x, y + width * 0.35);
        spine.lineTo(x - width * 0.3, y);
        spine.closePath();
        g2.setColor(faded(ICE.highlight(), alpha));
        g2.fill(left);
        g2.setColor(faded(ICE.shade(), alpha));
        g2.fill(right);
        g2.setColor(faded(ICE.body(), alpha));
        g2.fill(spine);
    }

    /** A four-point glint. */
    static void glint(Graphics2D g2, double x, double y, double r, Color color, double alpha) {
        if (r <= 0.2 || alpha <= 0) {
            return;
        }
        Path2D.Double star = new Path2D.Double();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            double reach = i % 2 == 0 ? r : r * 0.25;
            double px = x + Math.cos(a) * reach;
            double py = y + Math.sin(a) * reach;
            if (i == 0) {
                star.moveTo(px, py);
            } else {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        g2.setColor(faded(color, alpha));
        g2.fill(star);
    }

    /** A gob of tar: dark, with a glossy glint up and to the left. */
    static void glob(Graphics2D g2, double x, double y, double r, double alpha) {
        g2.setColor(faded(TAR.shade(), alpha));
        g2.fill(disc(x + r * 0.1, y + r * 0.12, r));
        g2.setColor(faded(TAR.body(), alpha));
        g2.fill(disc(x - r * 0.05, y - r * 0.05, r * 0.8));
        g2.setColor(faded(TAR_GLINT, alpha * 0.9));
        g2.fill(disc(x - r * 0.35, y - r * 0.38, r * 0.24));
    }

    /** A low bank of cloud rolling out in a ring along the ground: its centre, radius, thickness, colour and seed. */
    record Bank(double x, double y, double radius, double width, Color color, double alpha, int seed) {

        /** A bank rolling out from the middle of {@code blast}. */
        Bank(BlastDraw blast, double radius, double width, Color color, double alpha) {
            this(blast.x(), blast.y(), radius, width, color, alpha, blast.seed());
        }
    }

    private static final int BANK_LUMPS = 28;

    /**
     * Half of a bank: the far half (up the screen) before what stands in the middle, the near half after it. The band
     * is a thick ring, lit along its top and shaded below, with lumps along it so it reads as cloud.
     */
    static void bank(Graphics2D g2, Bank bank, boolean far) {
        if (bank.alpha() <= 0 || bank.width() <= 0.5 || bank.radius() <= 0) {
            return;
        }
        Tones tones = Tones.of(bank.color());
        Shape clip = g2.getClip();
        double r = bank.radius();
        double w = bank.width();
        g2.clip(new Rectangle2D.Double(bank.x() - r - w * 2, far ? bank.y() - r - w * 2 : bank.y(),
                (r + w * 2) * 2, r + w * 2));
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) w));
        g2.setColor(faded(tones.shade(), bank.alpha()));
        g2.draw(disc(bank.x(), bank.y() + w * 0.3, r));
        g2.setColor(faded(tones.highlight(), bank.alpha()));
        g2.draw(disc(bank.x(), bank.y() - w * 0.12, r));
        g2.setStroke(new BasicStroke((float) (w * 0.8)));
        g2.setColor(faded(bank.color(), bank.alpha()));
        g2.draw(disc(bank.x(), bank.y() + w * 0.05, r));
        g2.setStroke(stroke);
        List<Puff> lumps = new ArrayList<>();
        for (int i = 0; i < BANK_LUMPS; i++) {
            double angle = i * 2 * Math.PI / BANK_LUMPS + hash(bank.seed(), 900 + i) * 0.2;
            double ly = bank.y() + Math.sin(angle) * r;
            double lr = w * (0.35 + 0.4 * hash(bank.seed(), 950 + i));
            lumps.add(new Puff(bank.x() + Math.cos(angle) * r, ly - w * 0.25, lr, bank.color(), bank.alpha(), ly));
        }
        puffs(g2, lumps);
        g2.setClip(clip);
    }

    /** A ramp through {@code stops} at {@code t} 0, 1/(n-1), .. 1, held past its ends. */
    static Color ramp(double t, Color... stops) {
        double at = Easing.clamp01(t) * (stops.length - 1);
        int i = Math.min(stops.length - 2, (int) Math.floor(at));
        return mix(stops[i], stops[i + 1], at - i);
    }

    /** A ring on the ground. */
    static void ring(Graphics2D g2, double x, double y, double r, double width, Color color, double alpha) {
        if (r <= 0 || alpha <= 0) {
            return;
        }
        Stroke stroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) Math.max(1, width)));
        g2.setColor(faded(color, alpha));
        g2.draw(disc(x, y, r));
        g2.setStroke(stroke);
    }
}
