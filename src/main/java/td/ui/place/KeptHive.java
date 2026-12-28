package td.ui.place;

import td.ui.paint.FlatShapes;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.Rectangle2D;

/** The hive of straw the village keeps in its meadow: a small dark mouth at first, one lit from within as it stirs, and one torn wide once its brood comes out. */
final class KeptHive {

    private static final Color STRAW = new Color(0x392B16);
    private static final Color STRAW_LIT = new Color(0x493B21);
    private static final Color STRAW_DARK = new Color(0x261909);
    private static final Color BAND = new Color(0x1F1206);
    private static final Color HOLE = new Color(0x0D0703);
    private static final Color GLOW = new Color(0x8A5A1C);
    private static final Color GLOW_DEEP = new Color(0x4F2F0C);
    private static final Color TORN = new Color(0x704A1C);
    /** The floor inside the torn hive: darker than the straw round it, or it reads as a board set into it. */
    private static final Color FLOOR = new Color(0x3A220C);
    private static final Color INSIDE = new Color(0x331D0A);
    private static final double HALF = 0.87;
    private static final double TALL = 2.08;
    private static final double FOOT = -0.06;

    private KeptHive() {
    }

    /** How far its brood has come. */
    enum State {
        STILL, STIRRING, OPEN
    }

    static StandingPieces of(State state) {
        StandingPieces hive = new StandingPieces();
        hive.castRound(0.1, FOOT - 0.02, 0.98, 0.24);
        LaidPieces straw = new LaidPieces();
        Shape body = body();
        straw.lay(body, STRAW);
        straw.layWithin(body, new Ellipse2D.Double(HALF * 0.22, FOOT - TALL * 1.1, HALF * 1.7, TALL * 1.3), STRAW_DARK);
        straw.layWithin(body, new Ellipse2D.Double(-HALF * 1.5, FOOT - TALL * 1.12, HALF * 1.72, TALL * 0.82), STRAW_LIT);
        for (int i = 1; i <= 4; i++) {
            double at = FOOT - i * TALL * 0.2;
            straw.layWithin(body, new BasicStroke(0.05f).createStrokedShape(new QuadCurve2D.Double(-HALF * 1.1, at - 0.12, 0, at + 0.24, HALF * 1.1, at - 0.12)), BAND);
        }
        if (state == State.OPEN) {
            Area hole = new Area(LaidPieces.outline(-1.2, -0.86, -0.86, -0.9, -0.72, -1.02, -0.55, -0.92, -0.38, -0.98, -0.2, -0.8, -0.12, -0.52, -0.2, -0.3,
                    -0.16, -0.16, -1.2, -0.16));
            // The light of the inside lies on the torn straw all round it, and dies away upward.
            hive.back().layWithin(body, hole, TORN);
            Area within = new Area(hole);
            within.intersect(hole.createTransformedArea(AffineTransform.getTranslateInstance(-0.06, 0.07)));
            within.intersect(new Area(body));
            hive.back().lay(within, INSIDE);
            hive.back().layWithin(within, LaidPieces.outline(-1.2, -0.42, -0.62, -0.46, -0.42, -0.58, 0, -0.62, 0, 0, -1.2, 0), FLOOR);
            straw.layInto(hive.front(), hole);
            return hive;
        }
        hive.front().lay(straw, 0, 0);
        mouth(hive.front(), state == State.STIRRING);
        return hive;
    }

    /** Its small mouth, flat below, with a doorstep. */
    private static void mouth(LaidPieces onto, boolean lit) {
        double x = -0.42;
        double sill = -0.32;
        Area door = new Area(new Ellipse2D.Double(x - 0.17, sill - 0.32, 0.34, 0.5));
        door.intersect(new Area(new Rectangle2D.Double(x - 0.3, sill - 0.5, 0.6, 0.5)));
        onto.lay(door, lit ? GLOW : HOLE);
        if (lit) {
            onto.layWithin(door, new Ellipse2D.Double(x - 0.1, sill - 0.22, 0.27, 0.4), GLOW_DEEP);
        }
        onto.cut(BAND, x - 0.24, sill, x + 0.24, sill + 0.02, x + 0.22, sill + 0.07, x - 0.22, sill + 0.05);
    }

    private static Shape body() {
        Path2D.Double body = new Path2D.Double();
        FlatShapes.to(body, -HALF, FOOT - 0.1);
        body.curveTo(-HALF * 1.12, FOOT - TALL * 0.55, -HALF * 0.62, FOOT - TALL * 0.98, 0, FOOT - TALL);
        body.curveTo(HALF * 0.62, FOOT - TALL * 0.98, HALF * 1.12, FOOT - TALL * 0.55, HALF, FOOT - 0.1);
        body.curveTo(HALF * 0.5, FOOT + 0.11, -HALF * 0.5, FOOT + 0.11, -HALF, FOOT - 0.1);
        body.closePath();
        return body;
    }
}
