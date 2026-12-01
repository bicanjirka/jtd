package td.ui.enemy;

import td.ui.enemy.SignConcepts.Status;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

import static td.ui.enemy.EffectConcepts.alpha;
import static td.ui.enemy.EffectConcepts.mix;

/**
 * Concept art for the signals as symbols for the player, not things on the board: drawn flat in screen space, facing
 * the viewer, never through the board's camera angle, in one fixed light the same on every level (lighter above, a
 * crisp dark edge, a small soft shadow under it), closer to the interface than to the painted world. Each symbol is
 * drawn in a unit box ({@code -0.5..0.5}) scaled to its height in pixels. Lab code.
 */
final class SymbolConcepts {

    static final Color EDGE = new Color(0x14161a);
    static final Color BRASS = new Color(0xd2a456);
    static final Color GOLD = new Color(0xf2c660);
    static final Color RUBY = new Color(0xe0503c);
    static final Color SEAM = new Color(0x241e20);

    private SymbolConcepts() {
    }

    // ------------------------------------------------------------------ the hand

    /** Draws {@code body} in a unit box centred on ({@code x}, {@code y}), {@code h} pixels tall, {@code a} opaque. */
    static void at(Graphics2D g, double x, double y, double h, double a, java.util.function.Consumer<Graphics2D> body) {
        if (a <= 0.01) {
            return;
        }
        AffineTransform before = g.getTransform();
        Composite was = g.getComposite();
        if (a < 1) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) a));
        }
        g.translate(x, y);
        g.scale(h, h);
        body.accept(g);
        g.setTransform(before);
        g.setComposite(was);
    }

    /** A solid symbol part: its shadow, a fill lighter above, a crisp dark edge. */
    static void solid(Graphics2D g, Shape shape, Color base) {
        java.awt.geom.Rectangle2D b = shape.getBounds2D();
        g.setColor(alpha(Color.BLACK, 0.32));
        g.fill(AffineTransform.getTranslateInstance(0.03, 0.06).createTransformedShape(shape));
        g.setPaint(new GradientPaint(0, (float) b.getMinY(), mix(base, Color.WHITE, 0.32), 0, (float) b.getMaxY(),
                mix(base, Color.BLACK, 0.22)));
        g.fill(shape);
        g.setStroke(new BasicStroke(0.07f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(alpha(mix(base, EDGE, 0.75), 0.95));
        g.draw(shape);
    }

    /** A drawn line of a symbol: a seam, a crack, a sound wave. */
    static void line(Graphics2D g, Shape shape, Color c, double width) {
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(c);
        g.draw(shape);
    }

    /** A soft fixed halo round a symbol at its strongest. */
    static void halo(Graphics2D g, double x, double y, double r, Color c, double a) {
        EffectConcepts.glow(g, x, y, r, c, a);
    }

    static Path2D.Double poly(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        p.closePath();
        return p;
    }

    static Ellipse2D.Double disc(double x, double y, double r) {
        return new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
    }

    static Path2D.Double star(double x, double y, double outer, double inner, int points, double turn) {
        Path2D.Double p = new Path2D.Double();
        for (int i = 0; i < points * 2; i++) {
            double r = i % 2 == 0 ? outer : inner;
            double a = -Math.PI / 2 + turn + i * Math.PI / points;
            if (i == 0) {
                p.moveTo(x + Math.cos(a) * r, y + Math.sin(a) * r);
            } else {
                p.lineTo(x + Math.cos(a) * r, y + Math.sin(a) * r);
            }
        }
        p.closePath();
        return p;
    }

    // ------------------------------------------------------------------ over the enemy

    /** The rank over the head: a chevron, two, a star, a crown, {@code h} pixels tall. */
    static void rank(Graphics2D g, int rank, double x, double y, double h) {
        at(g, x, y, h, 1, u -> {
            switch (rank) {
                case 1, 2 -> {
                    for (int i = 0; i < rank; i++) {
                        double top = (rank == 1 ? -0.18 : -0.38) + i * 0.4;
                        solid(u, poly(-0.5, top + 0.3, 0, top, 0.5, top + 0.3, 0.5, top + 0.54, 0, top + 0.24, -0.5, top + 0.54),
                                BRASS);
                    }
                }
                case 3 -> solid(u, star(0, 0.04, 0.55, 0.24, 5, 0), GOLD);
                default -> {
                    solid(u, poly(-0.55, 0.38, -0.6, -0.32, -0.27, 0.02, 0, -0.48, 0.27, 0.02, 0.6, -0.32, 0.55, 0.38), GOLD);
                    solid(u, disc(0, 0.16, 0.12), RUBY);
                }
            }
        });
    }

    /** An affix pip: a coin of the affix's colour, its mark on it, a dot per tier. */
    static void pip(Graphics2D g, double x, double y, double h, Color c, int tier) {
        at(g, x, y, h, 1, u -> {
            solid(u, disc(0, 0, 0.5), c);
            line(u, new Line2D.Double(-0.22, 0.08, 0, -0.18), alpha(Color.WHITE, 0.9), 0.12);
            line(u, new Line2D.Double(0, -0.18, 0.22, 0.08), alpha(Color.WHITE, 0.9), 0.12);
            for (int i = 0; i < tier; i++) {
                u.setColor(Color.WHITE);
                u.fill(disc(-0.2 + i * 0.2, 0.26, 0.06));
            }
        });
    }

    /** A plain bead of {@code c}: a belt sign too small for its picture, or one past the belt's room. */
    static void bead(Graphics2D g, double x, double y, double r, Color c, double a) {
        at(g, x, y, r * 2, a, u -> solid(u, disc(0, 0, 0.5), c));
    }

    /** A belt status's bead: its colour, and a char's ember edge where it has one. */
    static void bead(Graphics2D g, double x, double y, double r, Status status, double a) {
        bead(g, x, y, r, status.color, a);
        ember(status).ifPresent(e -> at(g, x, y, r * 2, a, u -> line(u, disc(0, 0, 0.36), e, 0.2)));
    }

    /** The ember a charred sign glows with at its edge: char alone is too dark to find on a dark floor. */
    private static java.util.Optional<Color> ember(Status status) {
        return status == Status.SCORCHED ? java.util.Optional.of(new Color(0xe0682a)) : java.util.Optional.empty();
    }

    /** The silenced mark over the head: a speech bubble struck through. */
    static void silenced(Graphics2D g, double x, double y, double h, Color c, double a) {
        at(g, x, y, h, a, u -> {
            Area bubble = new Area(new RoundRectangle2D.Double(-0.5, -0.42, 1, 0.68, 0.5, 0.5));
            bubble.add(new Area(poly(-0.22, 0.2, -0.32, 0.48, 0.02, 0.24)));
            solid(u, bubble, mix(c, Color.WHITE, 0.45));
            for (int i = 0; i < 3; i++) {
                u.setColor(mix(c, EDGE, 0.5));
                u.fill(disc(-0.22 + i * 0.22, -0.08, 0.06));
            }
            line(u, new Line2D.Double(-0.55, 0.38, 0.55, -0.5), EDGE, 0.2);
            line(u, new Line2D.Double(-0.55, 0.38, 0.55, -0.5), new Color(0xff6a5a), 0.1);
        });
    }

    /** A plus sign rising off a healing enemy. */
    static void plus(Graphics2D g, double x, double y, double h, Color c, double a) {
        at(g, x, y, h, a, u -> {
            Area p = new Area(new RoundRectangle2D.Double(-0.16, -0.5, 0.32, 1, 0.14, 0.14));
            p.add(new Area(new RoundRectangle2D.Double(-0.5, -0.16, 1, 0.32, 0.14, 0.14)));
            solid(u, p, c);
        });
    }

    // ------------------------------------------------------------------ over the tower

    /** The upgrade arrow: a gold arrow bobbing over the tower. */
    static void arrow(Graphics2D g, double x, double y, double h, double t) {
        double bob = 0.06 * Math.sin(t * 3) * h;
        halo(g, x, y + bob, h * 0.9, GOLD, 0.3);
        at(g, x, y + bob, h, 1, u -> solid(u, poly(0, -0.5, 0.45, -0.02, 0.17, -0.02, 0.17, 0.5, -0.17, 0.5, -0.17, -0.02,
                -0.45, -0.02), new Color(0x8ed86a)));
    }

    /** The refund mark: a gold coin at the tower's foot that glints now and then. */
    static void coin(Graphics2D g, double x, double y, double h, double t) {
        double glint = Math.max(0, Math.sin(t * 2));
        at(g, x, y, h, 1, u -> {
            solid(u, disc(0, 0, 0.5), GOLD);
            u.setColor(alpha(mix(GOLD, EDGE, 0.5), 0.9));
            u.setStroke(new BasicStroke(0.08f));
            u.draw(disc(0, 0, 0.32));
            line(u, new Line2D.Double(0, -0.18, 0, 0.18), mix(GOLD, EDGE, 0.5), 0.1);
        });
        halo(g, x - h * 0.15, y - h * 0.15, h * 0.5, Color.WHITE, 0.7 * glint);
    }

    // ------------------------------------------------------------------ the belt's signs

    /**
     * What the unfilled part of a stacking sign is mixed toward: near black, its hue only a trace, so the filled part
     * stands out of it at the smallest sizes.
     */
    private static final Color EMPTY = new Color(0x111214);

    /**
     * One belt sign of {@code status} at {@code level} (1 light, 2 some, 3 heavy, 4 at its cap). Every sign is one bold
     * silhouette in its own colour, with no inner detail finer than its edge, so each reads at its smallest by shape and
     * hue alone. How far it stacks is one rule for all: the silhouette fills up from below in its colour, a quarter a
     * level, over its own colour dimmed; at the cap it is full, edged white and glows. A sign that does not stack is
     * full. {@code h} pixels tall, centred on ({@code x}, {@code y}).
     */
    static void sign(Graphics2D g, Status status, int level, double x, double y, double h, double t, double a) {
        Color c = status.color;
        boolean stacks = status.cap > 0;
        boolean capped = stacks && level == 4;
        if (capped) {
            halo(g, x, y, h * (1 + 0.08 * Math.sin(t * 4)), c, 0.5 * a);
        }
        double fill = stacks ? level / 4.0 : 1;
        at(g, x, y, h, a, u -> {
            Shape shape = silhouette(status);
            java.awt.geom.Rectangle2D b = shape.getBounds2D();
            u.setColor(alpha(Color.BLACK, 0.32));
            u.fill(AffineTransform.getTranslateInstance(0.03, 0.06).createTransformedShape(shape));
            u.setColor(mix(c, EMPTY, 0.82));
            u.fill(shape);
            Area full = new Area(shape);
            double line = b.getMaxY() - b.getHeight() * fill;
            full.intersect(new Area(new java.awt.geom.Rectangle2D.Double(b.getMinX() - 1, line, b.getWidth() + 2, 2)));
            // the filled part bright from top to bottom, so even a quarter of it reads against the dark rest
            u.setPaint(new GradientPaint(0, (float) b.getMinY(), mix(c, Color.WHITE, capped ? 0.6 : 0.45), 0,
                    (float) b.getMaxY(), mix(c, Color.WHITE, 0.12)));
            u.fill(full);
            u.setStroke(new BasicStroke(0.09f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            u.setColor(capped ? alpha(Color.WHITE, 0.95) : alpha(mix(c, EDGE, 0.8), 0.95));
            u.draw(shape);
            ember(status).ifPresent(e -> {
                // the char's ember, a line just inside its dark edge
                java.awt.Shape clip = u.getClip();
                u.clip(shape);
                line(u, shape, e, 0.12);
                u.setClip(clip);
            });
        });
    }

    /** Each belt status as one silhouette in the unit box, told apart by its outline alone. */
    private static Shape silhouette(Status status) {
        return switch (status) {
            case TOLL -> {
                // a bell and its clapper
                Path2D.Double bell = new Path2D.Double();
                bell.moveTo(-0.46, 0.28);
                bell.curveTo(-0.3, 0.16, -0.36, -0.46, 0, -0.46);
                bell.curveTo(0.36, -0.46, 0.3, 0.16, 0.46, 0.28);
                bell.closePath();
                Area a = new Area(bell);
                a.add(new Area(disc(0, 0.36, 0.13)));
                yield a;
            }
            // a four-pointed glint
            case EXPOSED -> star(0, 0, 0.54, 0.19, 4, 0);
            case VULNERABLE -> {
                // a disc split in two
                Area a = new Area(disc(0, 0, 0.46));
                a.subtract(new Area(poly(-0.07, -0.6, 0.07, -0.6, 0.07, 0.6, -0.07, 0.6)));
                yield a;
            }
            case PRIORITY -> {
                // a flag on its pole
                Area a = new Area(poly(-0.36, -0.5, -0.22, -0.5, -0.22, 0.5, -0.36, 0.5));
                a.add(new Area(poly(-0.22, -0.5, 0.48, -0.24, -0.22, 0.02)));
                yield a;
            }
            case SUNDERED -> {
                // a shield with a corner broken off
                Area a = new Area(shield(0, 0, false));
                a.subtract(new Area(poly(0.02, -0.6, 0.6, -0.6, 0.6, 0.06, 0.3, -0.08, 0.16, -0.3)));
                yield a;
            }
            case CRACKED -> {
                // a square plate cracked corner to corner
                Area a = new Area(new RoundRectangle2D.Double(-0.42, -0.42, 0.84, 0.84, 0.18, 0.18));
                a.subtract(new Area(poly(-0.6, -0.5, -0.46, -0.6, 0.02, -0.06, -0.08, 0.04)));
                a.subtract(new Area(poly(0.08, -0.04, -0.02, 0.06, 0.46, 0.6, 0.6, 0.5)));
                yield a;
            }
            case UNRAVELED -> {
                // a spool, its thread wound fat between two flanges and one loose end curling off it, so it never
                // reads as a letter
                Area a = new Area(new RoundRectangle2D.Double(-0.36, -0.5, 0.58, 0.16, 0.08, 0.08));
                a.add(new Area(new RoundRectangle2D.Double(-0.36, 0.34, 0.58, 0.16, 0.08, 0.08)));
                a.add(new Area(new Ellipse2D.Double(-0.3, -0.38, 0.46, 0.76)));
                Path2D.Double loose = new Path2D.Double();
                loose.moveTo(0.1, 0.12);
                loose.curveTo(0.38, 0.0, 0.5, 0.2, 0.42, 0.36);
                loose.curveTo(0.36, 0.48, 0.5, 0.56, 0.56, 0.48);
                a.add(new Area(new BasicStroke(0.11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(loose)));
                yield a;
            }
            case SINGED -> {
                // a flame: one tall tip, a smaller tongue to its side
                Path2D.Double flame = new Path2D.Double();
                flame.moveTo(0, 0.5);
                flame.curveTo(-0.34, 0.5, -0.46, 0.2, -0.3, -0.16);
                flame.curveTo(-0.22, 0.0, -0.16, 0.04, -0.08, 0.02);
                flame.curveTo(-0.12, -0.2, 0.0, -0.4, 0.1, -0.54);
                flame.curveTo(0.2, -0.3, 0.44, -0.08, 0.4, 0.2);
                flame.curveTo(0.36, 0.42, 0.18, 0.5, 0, 0.5);
                flame.closePath();
                yield flame;
            }
            case SCORCHED -> {
                // a splash of char: a ragged burst
                Path2D.Double p = new Path2D.Double();
                double[] reach = {0.5, 0.36, 0.46, 0.4, 0.5, 0.34, 0.44};
                for (int i = 0; i < 14; i++) {
                    double r = i % 2 == 0 ? reach[i / 2] : 0.24;
                    double ang = -Math.PI / 2 + i * Math.PI / 7;
                    if (i == 0) {
                        p.moveTo(Math.cos(ang) * r, Math.sin(ang) * r);
                    } else {
                        p.lineTo(Math.cos(ang) * r, Math.sin(ang) * r);
                    }
                }
                p.closePath();
                yield p;
            }
            case SICKENED -> {
                // a drop
                Path2D.Double drop = new Path2D.Double();
                drop.moveTo(0, -0.52);
                drop.curveTo(0.16, -0.26, 0.38, -0.06, 0.38, 0.16);
                drop.curveTo(0.38, 0.62, -0.38, 0.62, -0.38, 0.16);
                drop.curveTo(-0.38, -0.06, -0.16, -0.26, 0, -0.52);
                drop.closePath();
                yield drop;
            }
            case WITHERED -> {
                // a leaf on its stalk, slanting
                Path2D.Double leaf = new Path2D.Double();
                leaf.moveTo(-0.3, 0.3);
                leaf.curveTo(-0.38, -0.16, 0.02, -0.46, 0.48, -0.46);
                leaf.curveTo(0.46, 0.0, 0.14, 0.34, -0.3, 0.3);
                leaf.closePath();
                Area a = new Area(leaf);
                a.add(new Area(new BasicStroke(0.12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                        .createStrokedShape(new Line2D.Double(-0.3, 0.3, -0.46, 0.48))));
                yield a;
            }
            case DEAD_ZONE -> {
                // a ring struck through: nothing here
                Area a = new Area(disc(0, 0, 0.48));
                a.subtract(new Area(disc(0, 0, 0.3)));
                Path2D.Double bar = new Path2D.Double();
                bar.moveTo(-0.34, -0.34);
                bar.lineTo(0.34, 0.34);
                a.add(new Area(new BasicStroke(0.18f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND).createStrokedShape(bar)));
                yield a;
            }
            case REVEALED -> {
                // an eye, its pupil cut through
                Path2D.Double eye = new Path2D.Double();
                eye.moveTo(-0.52, 0);
                eye.quadTo(0, -0.56, 0.52, 0);
                eye.quadTo(0, 0.56, -0.52, 0);
                eye.closePath();
                Area a = new Area(eye);
                a.subtract(new Area(disc(0, 0, 0.14)));
                yield a;
            }
            default -> disc(0, 0, 0.42);
        };
    }

    private static Path2D.Double shield(double x, double y, boolean dented) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x - 0.4, y - 0.42);
        if (dented) {
            p.lineTo(x - 0.05, y - 0.42);
            p.lineTo(x + 0.02, y - 0.3);
            p.lineTo(x + 0.1, y - 0.42);
        }
        p.lineTo(x + 0.4, y - 0.42);
        p.curveTo(x + 0.42, y + 0.05, x + 0.25, y + 0.3, x, y + 0.48);
        p.curveTo(x - 0.25, y + 0.3, x - 0.42, y + 0.05, x - 0.4, y - 0.42);
        p.closePath();
        return p;
    }
}
