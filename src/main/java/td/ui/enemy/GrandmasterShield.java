package td.ui.enemy;

import td.ui.being.BeingPainter;
import td.ui.being.BeingPoint;
import td.ui.being.BeingSketch;
import td.ui.enemy.GrandmasterPoses.Square;
import td.ui.paint.Easing;
import td.ui.paint.FlatShapes;
import td.ui.render.GrandmasterShieldDraw;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.ArrayList;
import java.util.List;

/**
 * The great shield the Grandmaster carries into its fight, half before it and half at its side, so that some of it stands
 * out past its body whichever way it walks: two squares of a chessboard over two, in a rim of its own each, so that one
 * that cracks breaks the outline too. It bends back along its middle, so it never shows its edge alone.
 */
final class GrandmasterShield {

    /** Which way it faces, out of the way its bearer walks, and where it is held. */
    private static final double TURN = Math.toRadians(54);
    private static final double AHEAD = 0.75;
    private static final double ASIDE = 1.6;
    private static final double BEND = Math.toRadians(20);
    private static final double FOOT = 0.15;
    private static final double WIDE = 1.6;
    private static final double TALL = 1.75;
    private static final double INSIDE_RIM = 0.74;
    private static final double THICK = 0.1;
    private static final double FACE_OUT = 0.16;
    /** A whole square's corners, and those of one that has cracked, each from its inner low corner to its outer high one. */
    private static final double[][] WHOLE = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
    private static final double[][] CHIPPED = {{0, 0}, {0.9, 0}, {0.5, 0.5}, {0, 0.7}};

    /** What is left of a square once it breaks off, how far out the low ones and the high ones land, and when. */
    private static final double[][] BROKEN_OFF = {{0.04, 0.02}, {0.95, 0.06}, {0.9, 0.72}, {0.6, 0.94}, {0.06, 0.88}};
    private static final double THROWN = 0.25;
    private static final double THROWN_FAR = 1.1;
    /** How much of its size it has once it lies flat, seen whole from above where it stood foreshortened. */
    private static final double LYING = 0.72;
    private static final double STAGGER = 0.2;
    private static final double LAST_FALLS = 1 + STAGGER * (GrandmasterPoses.SQUARES - 1);
    private static final double FLASHES = 0.12;
    private static final double FADES = 0.7;

    private GrandmasterShield() {
    }

    static void held(BeingSketch b, GrandmasterPoses worn, double sway) {
        for (int i = 0; i < GrandmasterPoses.SQUARES; i++) {
            square(b, i, worn.square(i), sway);
        }
    }

    private static void square(BeingSketch b, int i, Square square, double sway) {
        boolean pale = isPale(i);
        boolean cracked = square == Square.CRACKED;
        double[][] shape = cracked ? CHIPPED : WHOLE;
        Color face = switch (square) {
            case WHOLE -> pale ? GrandmasterBeing.IVORY : GrandmasterBeing.PLUM;
            case LIT -> pale ? GrandmasterBeing.MAGENTA_LIT : GrandmasterBeing.MAGENTA;
            case CRACKED -> GrandmasterBeing.PLUM_DARK;
        };
        for (int front = -1; front <= 1; front += 2) {
            double[] from = at(i, -front, WIDE / 2, FOOT + TALL, sway);
            b.facet(cracked ? GrandmasterBeing.SHADE : GrandmasterBeing.IVORY, false, from[0], from[1], from[2], face(i, shape, 1, front * THICK, sway));
            b.facet(face, true, from[0], from[1], from[2], face(i, shape, INSIDE_RIM, front * FACE_OUT, sway));
        }
    }

    /** Its squares come down one after another, each tipping over outward until it lies, and fade there. */
    static void paintPieces(Graphics2D g2, GrandmasterShieldDraw draw) {
        double alpha = 1 - Easing.inOut(FADES, 1, draw.share());
        double lit = Math.max(0, 1 - draw.share() / FLASHES);
        for (int i = GrandmasterPoses.SQUARES - 1; i >= 0; i--) {
            double t = Easing.clamp01(draw.share() / GrandmasterShieldDraw.LANDS * LAST_FALLS - STAGGER * (GrandmasterPoses.SQUARES - 1 - i));
            Piece piece = new Piece(i, t * t * Math.PI / 2, t * t);
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(GrandmasterBeing.IVORY, Color.WHITE, lit), alpha));
            g2.fill(piece.lies(draw, 1));
            g2.setColor(EnemyEffects.faded(BeingPainter.mix(isPale(i) ? GrandmasterBeing.MAGENTA : GrandmasterBeing.PLUM, Color.WHITE, lit), alpha));
            g2.fill(piece.lies(draw, INSIDE_RIM));
        }
    }

    /** Square {@code i} of it, {@code over} tipped outward in radians, {@code down} of the way to the ground. */
    private record Piece(int i, double over, double down) {

        private Shape lies(GrandmasterShieldDraw draw, double share) {
            double cos = Math.cos(draw.heading());
            double sin = Math.sin(draw.heading());
            double faces = TURN + (this.i % 2 == 0 ? BEND : -BEND);
            double foot = (FOOT + (this.i < 2 ? TALL : 0)) * (1 - this.down);
            double thrown = this.down * (this.i < 2 ? THROWN_FAR : THROWN);
            List<double[]> corners = face(this.i, BROKEN_OFF, share * (1 - (1 - LYING) * this.down), 0, 0);
            double[][] shown = new double[corners.size()][];
            for (int k = 0; k < shown.length; k++) {
                double[] corner = corners.get(k);
                double up = corner[2] - FOOT - (this.i < 2 ? TALL : 0);
                double out = thrown + up * Math.sin(this.over);
                BeingPoint at = new BeingPoint(corner[0] + out * Math.cos(faces), corner[1] + out * Math.sin(faces),
                        foot + up * Math.cos(this.over)).turned(cos, sin, 0);
                shown[k] = new double[] {draw.x() + at.x() * draw.radius(), draw.y() + at.screenY() * draw.radius()};
            }
            return FlatShapes.polygon(shown);
        }
    }

    private static boolean isPale(int i) {
        return (i % 2 == 0) == (i < 2);
    }

    /**
     * The corners of square {@code i}, drawn in to {@code share} round their own middle, so that the face of a chipped one
     * keeps before its rim; the first two squares stand over the others.
     */
    private static List<double[]> face(int i, double[][] shape, double share, double out, double sway) {
        double across = 0;
        double high = 0;
        for (double[] corner : shape) {
            across += corner[0] / shape.length;
            high += corner[1] / shape.length;
        }
        List<double[]> corners = new ArrayList<>();
        for (double[] corner : shape) {
            double along = (across + (corner[0] - across) * share) * WIDE;
            double up = (high + (corner[1] - high) * share) * TALL * (i < 2 ? 1 : -1);
            corners.add(at(i, out, along, FOOT + TALL + up, sway));
        }
        return corners;
    }

    /**
     * The point {@code along} from its bend and {@code out} from the face of the half that square {@code i} is on,
     * {@code z} up, as its bearer stands.
     */
    private static double[] at(int i, double out, double along, double z, double sway) {
        double side = i % 2 == 0 ? 1 : -1;
        double faces = TURN + side * BEND;
        return new double[] {AHEAD + out * Math.cos(faces) - side * along * Math.sin(faces),
            ASIDE + sway + out * Math.sin(faces) + side * along * Math.cos(faces), z};
    }
}
