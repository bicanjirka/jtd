package td.ui.tower;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;

/**
 * The Doom's head as a curse carries it in flight: the head that bites, with its jaw shut. Built once at a size of one,
 * its upper teeth along {@code y = 0}; the ringed head keeps its horns as they sweep, the bare one splays them out past
 * its kernel, so at play size it reads as a wide V.
 */
final class CurseGlyphs {

    /** How much the bare head's horns grow from their roots, and how far they turn out, in radians. */
    private static final double SPLAYED_HORNS = 1.6;
    private static final double SPLAY = 0.45;

    /** The head inside a rune ring: its brow, its horns and its shut jaw. */
    static final Shape DOOM_RINGED = ringed();
    /** The head without its ring: its brow, its jaw and its horns splayed. */
    static final Shape DOOM_SPLAYED = splayed();
    /** Its two slit eyes. */
    static final Shape DOOM_EYES = eyes();

    private CurseGlyphs() {
    }

    private static Shape ringed() {
        Area head = new Area(brow());
        head.add(new Area(jaw()));
        for (int side = -1; side <= 1; side += 2) {
            head.add(new Area(horn(side)));
        }
        return head;
    }

    private static Shape splayed() {
        Area head = new Area(brow());
        head.add(new Area(jaw()));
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

    /** The brow: a dome, its edge set with three uneven fangs hanging down. */
    private static Shape brow() {
        double top = -0.62;
        Path2D.Double dome = new Path2D.Double();
        dome.moveTo(-0.42, 0);
        dome.curveTo(-0.525, -0.25, -0.4, top, 0, top);
        dome.curveTo(0.4, top, 0.525, -0.25, 0.42, 0);
        dome.quadTo(0, -0.05, -0.42, 0);
        dome.closePath();
        Area brow = new Area(dome);
        brow.add(new Area(fang(-0.25, -0.02, 0.11, 0.3, 1)));
        brow.add(new Area(fang(0.275, -0.02, 0.095, 0.23, 1)));
        brow.add(new Area(fang(0.04, -0.03, 0.055, 0.1, 1)));
        return brow;
    }

    /** A horn, {@code side} -1 left or 1 right: a mass a third of the brow wide at its root, sweeping out and up. */
    private static Shape horn(int side) {
        double top = -0.62;
        Path2D.Double horn = new Path2D.Double();
        horn.moveTo(side * 0.06, top + 0.06);
        horn.quadTo(side * 0.425, top - 0.05, side * 0.61, top - 0.44);
        horn.quadTo(side * 0.65, top - 0.05, side * 0.43, top + 0.2);
        horn.closePath();
        return horn;
    }

    /** The shut jaw hanging from the brow's edge: a deep bowl, three uneven fangs up. */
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
