package td.ui.place;

import td.path.Vec2;
import td.ui.render.PlaceDraw;

import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;

/**
 * The village's windmill: a stone foot, a body that tapers, a cap, and before them four sails, a picture of their own that
 * turns round the hub. Lived in, its window is lit; deserted it is dark and the canvas of one sail hangs torn.
 */
final class HiveMill {

    /** Where the sails turn, in cells from the middle of the mill's foot. */
    static final Vec2 HUB = new Vec2(-0.03, -0.77);
    /** The heading the sails are at before any wind, in radians: aslant, since an upright cross reads as a sign. */
    private static final double AT_FIRST = 0.36;
    /** In radians a second, in full wind. */
    private static final double TURNS = 0.4;
    private static final double FOOT = -0.08;
    private static final int SAILS = 4;
    private static final double LONG = 0.52;
    private static final Color HOLE = new Color(0x120D0A);
    private static final Look LIVED_IN = new Look(new Plane(new Color(0x4B453D), new Color(0x332E29)), new Plane(new Color(0x625241), new Color(0x43372C)),
            new Plane(new Color(0x543428), new Color(0x40251B)), new Sail(new Color(0x6C5D42), new Color(0x2A1D13)));
    private static final Look DESERTED = new Look(new Plane(new Color(0x302C28), new Color(0x211D1A)), new Plane(new Color(0x382F28), new Color(0x261F1A)),
            new Plane(new Color(0x362924), new Color(0x281C18)), new Sail(new Color(0x5A4F41), new Color(0x1A120D)));

    private HiveMill() {
    }

    /** One matter in the light and away from it. */
    private record Plane(Color lit, Color shade) {
    }

    private record Sail(Color canvas, Color wood) {
    }

    private record Look(Plane stone, Plane wall, Plane cap, Sail sail) {
    }

    private static Look look(boolean lives) {
        return lives ? LIVED_IN : DESERTED;
    }

    /** All of it but the sails. */
    static StandingPieces of(boolean lives) {
        Look look = look(lives);
        StandingPieces mill = new StandingPieces();
        mill.castFlat(-0.32, FOOT, 0.3, FOOT - 0.36, 0.66, FOOT - 0.34, 0.66, FOOT - 0.12, 0.4, FOOT + 0.05, -0.26, FOOT + 0.05);
        LaidPieces front = mill.front();
        front.cut(look.wall().lit(), -0.27, FOOT - 0.14, -0.18, FOOT - 0.66, 0.18, FOOT - 0.66, 0.27, FOOT - 0.14);
        front.cut(look.wall().shade(), 0.07, FOOT - 0.14, 0.05, FOOT - 0.66, 0.18, FOOT - 0.66, 0.27, FOOT - 0.14);
        front.cut(look.stone().lit(), -0.33, FOOT, -0.3, FOOT - 0.17, 0.3, FOOT - 0.17, 0.33, FOOT);
        front.cut(look.stone().shade(), 0.08, FOOT, 0.07, FOOT - 0.17, 0.3, FOOT - 0.17, 0.33, FOOT);
        front.cut(look.cap().lit(), -0.24, FOOT - 0.62, -0.17, FOOT - 0.8, -0.02, FOOT - 0.92, 0.05, FOOT - 0.92, 0.18, FOOT - 0.8, 0.24, FOOT - 0.62);
        front.cut(look.cap().shade(), 0.06, FOOT - 0.62, 0.05, FOOT - 0.92, 0.18, FOOT - 0.8, 0.24, FOOT - 0.62);
        front.lay(new Rectangle2D.Double(-0.09, FOOT - 0.42, 0.1, 0.13), lives ? HiveHouses.WINDOW : HOLE);
        front.lay(new Rectangle2D.Double(0.02, FOOT - 0.24, 0.14, 0.24), HOLE);
        return mill;
    }

    /** The sails, laid round the hub as they stand at heading 0. */
    static LaidPieces sails(boolean lives) {
        Look look = look(lives);
        LaidPieces sails = new LaidPieces();
        for (int i = 0; i < SAILS; i++) {
            LaidPieces sail = new LaidPieces();
            if (lives || i > 0) {
                sail.cut(look.sail().canvas(), 0.13, 0, LONG, 0, LONG, 0.13, 0.13, 0.11);
            } else {
                sail.cut(look.sail().canvas(), 0.13, 0, 0.36, 0, 0.29, 0.05, 0.31, 0.12, 0.23, 0.07, 0.2, 0.13, 0.13, 0.11);
            }
            sail.cut(look.sail().wood(), 0, -0.025, LONG + 0.02, -0.02, LONG + 0.02, 0.02, 0, 0.025);
            sails.lay(sail, AffineTransform.getQuadrantRotateInstance(i));
        }
        sails.lay(new Ellipse2D.Double(-0.05, -0.05, 0.1, 0.1), look.sail().wood());
        return sails;
    }

    /** The heading of the sails in {@code place}, in radians: as far round as the wind has turned them. */
    static double heading(PlaceDraw place) {
        return AT_FIRST + TURNS * place.blown();
    }
}
