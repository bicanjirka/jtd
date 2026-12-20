package td.ui.enemy;

import td.ui.paint.Stamps;
import td.ui.render.EnemyHiddenDraw;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;

/**
 * Paints the outline of a hidden enemy through what stands before it: a thin dashed line in one pale tone, the
 * same for every enemy, where a boon's rim is whole and coloured.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class EnemyHiddenArt {

    private static final Color LINE = new Color(0xe6ebf2);
    private static final Color UNDER = new Color(0x14161a);
    private static final float UNDER_ALPHA = 0.5f;
    /** The line's width in board pixels, and the darker one's under it, which parts it from a boss's pale parts. */
    private static final float WIDTH = 0.9f;
    private static final float UNDER_WIDTH = 1.7f;
    /** About how long a dash and the gap after it are: a whole number of them goes round. */
    private static final float DASH = 4.4f;
    private static final float MITER = 10f;
    private static final double FLATNESS = 0.1;

    private EnemyHiddenArt() {
    }

    /** The kept pictures of one outline, whole and dark or dashed and pale. */
    private record Look(Shape outline, boolean under) {
    }

    static void paint(Graphics2D g2, EnemyHiddenDraw hidden) {
        Shape outline = EnemySprites.outline(hidden.standing());
        Composite composite = g2.getComposite();
        if (hidden.through() > 0f) {
            stamp(g2, hidden, new Look(outline, true), UNDER_ALPHA * hidden.through());
        }
        stamp(g2, hidden, new Look(outline, false), 1f);
        g2.setComposite(composite);
    }

    private static void stamp(Graphics2D g2, EnemyHiddenDraw hidden, Look look, float alpha) {
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * hidden.strength()));
        Stamps.paint(g2, look, hidden.standing().x(), hidden.standing().y(), look.outline()::getBounds2D, g -> draw(g, look));
    }

    private static void draw(Graphics2D g, Look look) {
        Path2D edge = outerEdge(look.outline());
        if (look.under()) {
            g.setStroke(new BasicStroke(UNDER_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(UNDER);
        } else {
            double round = lengthOf(edge);
            float dash = (float) (round / Math.max(1, Math.round(round / DASH)) / 2);
            g.setStroke(new BasicStroke(WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, MITER, new float[]{dash, dash}, 0f));
            g.setColor(LINE);
        }
        g.draw(edge);
    }

    /** The longest of {@code outline}'s paths: a hole between two limbs would read as a ring of its own. */
    private static Path2D outerEdge(Shape outline) {
        Path2D longest = new Path2D.Double();
        double most = 0;
        Path2D path = new Path2D.Double();
        double[] at = new double[6];
        for (PathIterator i = outline.getPathIterator(null, FLATNESS); !i.isDone(); i.next()) {
            switch (i.currentSegment(at)) {
                case PathIterator.SEG_MOVETO -> {
                    path = new Path2D.Double();
                    path.moveTo(at[0], at[1]);
                }
                case PathIterator.SEG_LINETO -> path.lineTo(at[0], at[1]);
                default -> {
                    path.closePath();
                    double length = lengthOf(path);
                    if (length > most) {
                        most = length;
                        longest = path;
                    }
                }
            }
        }
        return longest;
    }

    private static double lengthOf(Path2D path) {
        double length = 0;
        double[] at = new double[6];
        double startX = 0;
        double startY = 0;
        double x = 0;
        double y = 0;
        for (PathIterator i = path.getPathIterator(null); !i.isDone(); i.next()) {
            int kind = i.currentSegment(at);
            double toX = kind == PathIterator.SEG_CLOSE ? startX : at[0];
            double toY = kind == PathIterator.SEG_CLOSE ? startY : at[1];
            if (kind == PathIterator.SEG_MOVETO) {
                startX = toX;
                startY = toY;
            } else {
                length += Math.hypot(toX - x, toY - y);
            }
            x = toX;
            y = toY;
        }
        return length;
    }
}
