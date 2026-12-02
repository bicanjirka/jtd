package td.ui.tower;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;

/**
 * The Doom's demon head, one shape for the head that bites and the curse that carries it: a brow, two horns swept out
 * and up, a jaw, two slit eyes. Built once at a size of one, centred on {@code x = 0}, the brow's edge along
 * {@code y = 0}; the jaw hangs from its own edge at {@code y = 0}, to be moved down by as far as it is open.
 */
final class DoomHeadShapes {

    /** How much the bare curse's horns grow from their roots, and how far they turn out, in radians. */
    private static final double SPLAYED_HORNS = 1.6;
    private static final double SPLAY = 0.45;
    private static final double TOP = -0.62;

    /** The brow: a dome, its edge set with three uneven fangs hanging down. */
    static final Shape BROW = brow();
    /** The left horn, and the right. */
    static final Shape HORN_LEFT = sweptHorn(-1);
    static final Shape HORN_RIGHT = sweptHorn(1);
    /** The brow and its horns, as one mass. */
    static final Shape HEAD = head();
    /** The jaw: a deep bowl, three uneven fangs up. */
    static final Shape JAW = jaw();
    /** Its two slit eyes. */
    static final Shape EYES = eyes();
    /** The shut head inside a curse's rune ring: its brow, its horns and its jaw. */
    static final Shape CURSE_RINGED = ringed();
    /** The shut head of a curse without its ring: its horns splayed, so at play size it reads as a wide V. */
    static final Shape CURSE_SPLAYED = splayed();

    private DoomHeadShapes() {
    }

    /** The horn on {@code side}, -1 left or 1 right. */
    static Shape horn(int side) {
        return side < 0 ? HORN_LEFT : HORN_RIGHT;
    }

    private static Shape head() {
        Area head = new Area(BROW);
        head.add(new Area(HORN_LEFT));
        head.add(new Area(HORN_RIGHT));
        return head;
    }

    private static Shape ringed() {
        Area head = new Area(HEAD);
        head.add(new Area(JAW));
        return head;
    }

    private static Shape splayed() {
        Area head = new Area(BROW);
        head.add(new Area(JAW));
        for (int side = -1; side <= 1; side += 2) {
            double rootX = side * 0.25;
            double rootY = -0.5;
            AffineTransform grown = AffineTransform.getTranslateInstance(rootX, rootY);
            grown.rotate(side * SPLAY);
            grown.scale(SPLAYED_HORNS, SPLAYED_HORNS);
            grown.translate(-rootX, -rootY);
            head.add(new Area(grown.createTransformedShape(horn(side))));
        }
        return head;
    }

    private static Shape brow() {
        Path2D.Double dome = new Path2D.Double();
        dome.moveTo(-0.42, 0);
        dome.curveTo(-0.525, -0.25, -0.4, TOP, 0, TOP);
        dome.curveTo(0.4, TOP, 0.525, -0.25, 0.42, 0);
        dome.quadTo(0, -0.05, -0.42, 0);
        dome.closePath();
        Area brow = new Area(dome);
        brow.add(new Area(fang(-0.25, -0.02, 0.11, 0.3, 1)));
        brow.add(new Area(fang(0.275, -0.02, 0.095, 0.23, 1)));
        brow.add(new Area(fang(0.04, -0.03, 0.055, 0.1, 1)));
        return brow;
    }

    /** A mass a third of the brow wide at its root on the brow's top, tapering as it sweeps out and up past the brow. */
    private static Shape sweptHorn(double side) {
        Path2D.Double horn = new Path2D.Double();
        horn.moveTo(side * 0.06, TOP + 0.06);
        horn.quadTo(side * 0.425, TOP - 0.05, side * 0.61, TOP - 0.44);
        horn.quadTo(side * 0.65, TOP - 0.05, side * 0.43, TOP + 0.2);
        horn.closePath();
        return horn;
    }

    private static Shape jaw() {
        Path2D.Double bowl = new Path2D.Double();
        bowl.moveTo(-0.5, 0);
        bowl.quadTo(0, 0.6, 0.5, 0);
        bowl.quadTo(0, -0.03, -0.5, 0);
        bowl.closePath();
        Area jaw = new Area(bowl);
        jaw.add(new Area(fang(-0.225, 0.02, 0.1, 0.21, -1)));
        jaw.add(new Area(fang(0.25, 0.02, 0.08, 0.16, -1)));
        jaw.add(new Area(fang(0.01, 0.01, 0.05, 0.07, -1)));
        return jaw;
    }

    /** A fang from a root {@code wide} across at {@code x, y}, {@code tall} long, pointing down (1) or up (-1). */
    private static Shape fang(double x, double y, double wide, double tall, int down) {
        Path2D.Double fang = new Path2D.Double();
        fang.moveTo(x - wide, y);
        fang.quadTo(x - wide * 0.4, y + down * tall * 0.6, x + wide * 0.15, y + down * tall);
        fang.quadTo(x + wide * 0.5, y + down * tall * 0.45, x + wide, y);
        fang.closePath();
        return fang;
    }

    private static Shape eyes() {
        Path2D.Double eyes = new Path2D.Double();
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 0.19;
            double y = -0.27;
            eyes.moveTo(x - side * 0.11, y - 0.07);
            eyes.lineTo(x + side * 0.1, y + 0.02);
            eyes.lineTo(x - side * 0.06, y + 0.05);
            eyes.closePath();
        }
        return eyes;
    }
}
