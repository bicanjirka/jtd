package td.ui.paint;

import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * The game's own digits as plain strokes, the way a child writes them: a skeleton per digit that a pen of the digit's
 * weight draws. Every digit takes the same box, so a number of them stands still while it counts. The few capitals the
 * board writes beside them take the same box and the same pen.
 */
final class DigitShapes {

    /** A digit's width, stroke included, as a share of its height. */
    static final double DIGIT_WIDTH = 0.52;
    /** A regular digit's stroke, as a share of its height. */
    static final float WEIGHT = 0.17f;
    /** A crit's digit's stroke, as a share of its height. */
    static final float HEAVY_WEIGHT = 0.23f;

    // The skeleton's box: the stroke reaches half a regular weight past it, so the drawn digit is one high.
    private static final double TOP = -0.5 + WEIGHT / 2;
    private static final double BOTTOM = 0.5 - WEIGHT / 2;
    private static final double LEFT = -DIGIT_WIDTH / 2 + WEIGHT / 2;
    private static final double RIGHT = DIGIT_WIDTH / 2 - WEIGHT / 2;
    private static final double HIGH = BOTTOM - TOP;
    private static final double WIDE = RIGHT - LEFT;

    private static final Shape[] SKELETONS = {zero(), one(), two(), three(), four(), five(), six(), seven(), eight(),
        nine()};

    private DigitShapes() {
    }

    /**
     * Capital {@code letter}'s skeleton, in a digit's box.
     *
     * @throws IllegalArgumentException for a letter the board never writes
     */
    static Shape letter(char letter) {
        Path2D.Double path = new Path2D.Double();
        switch (letter) {
            case 'A' -> {
                path.moveTo(x(0), y(1));
                path.lineTo(x(0.5), y(0));
                path.lineTo(x(1), y(1));
                path.moveTo(x(0.22), y(0.62));
                path.lineTo(x(0.78), y(0.62));
            }
            case 'E' -> {
                path.moveTo(x(1), y(0));
                path.lineTo(x(0), y(0));
                path.lineTo(x(0), y(1));
                path.lineTo(x(1), y(1));
                path.moveTo(x(0), y(0.5));
                path.lineTo(x(0.8), y(0.5));
            }
            case 'H' -> {
                path.moveTo(x(0), y(0));
                path.lineTo(x(0), y(1));
                path.moveTo(x(1), y(0));
                path.lineTo(x(1), y(1));
                path.moveTo(x(0), y(0.5));
                path.lineTo(x(1), y(0.5));
            }
            case 'L' -> {
                path.moveTo(x(0), y(0));
                path.lineTo(x(0), y(1));
                path.lineTo(x(1), y(1));
            }
            case 'T' -> {
                path.moveTo(x(-0.04), y(0));
                path.lineTo(x(1.04), y(0));
                path.moveTo(x(0.5), y(0));
                path.lineTo(x(0.5), y(1));
            }
            default -> throw new IllegalArgumentException("No shape for " + letter);
        }
        return path;
    }

    /** Digit {@code digit}'s skeleton, one high and {@link #DIGIT_WIDTH} wide once drawn, centred on the origin. */
    static Shape skeleton(int digit) {
        return SKELETONS[digit];
    }

    private static double x(double share) {
        return LEFT + WIDE * share;
    }

    private static double y(double share) {
        return TOP + HIGH * share;
    }

    private static Shape zero() {
        return new Ellipse2D.Double(LEFT, TOP, WIDE, HIGH);
    }

    private static Shape one() {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x(0.12), y(0.2));
        path.lineTo(x(0.62), y(0));
        path.lineTo(x(0.62), y(1));
        return path;
    }

    private static Shape two() {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x(0), y(0.24));
        path.curveTo(x(0.02), y(-0.04), x(1.0), y(-0.06), x(1.0), y(0.26));
        path.curveTo(x(1.0), y(0.48), x(0.2), y(0.72), x(0), y(1));
        path.lineTo(x(1.04), y(1));
        return path;
    }

    private static Shape three() {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x(0.02), y(0.14));
        path.curveTo(x(0.3), y(-0.06), x(1.0), y(-0.02), x(0.96), y(0.24));
        path.curveTo(x(0.94), y(0.42), x(0.6), y(0.47), x(0.36), y(0.47));
        path.curveTo(x(0.8), y(0.47), x(1.06), y(0.6), x(1.02), y(0.78));
        path.curveTo(x(0.98), y(1.04), x(0.24), y(1.08), x(0), y(0.86));
        return path;
    }

    private static Shape four() {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x(0.62), y(0));
        path.lineTo(x(-0.02), y(0.7));
        path.lineTo(x(1.04), y(0.7));
        path.moveTo(x(0.8), y(0.36));
        path.lineTo(x(0.8), y(1));
        return path;
    }

    private static Shape five() {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x(0.98), y(0));
        path.lineTo(x(0.06), y(0));
        path.lineTo(x(0.02), y(0.44));
        path.curveTo(x(0.36), y(0.32), x(1.04), y(0.34), x(1.02), y(0.68));
        path.curveTo(x(1.0), y(1.04), x(0.2), y(1.06), x(0), y(0.86));
        return path;
    }

    private static Shape six() {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x(0.9), y(0.04));
        path.curveTo(x(0.4), y(-0.06), x(0), y(0.2), x(0), y(0.66));
        path.append(new Ellipse2D.Double(x(0), y(0.36), WIDE, HIGH * 0.64), false);
        return path;
    }

    private static Shape seven() {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(x(-0.02), y(0));
        path.lineTo(x(1.02), y(0));
        path.lineTo(x(0.3), y(1));
        return path;
    }

    private static Shape eight() {
        Path2D.Double path = new Path2D.Double();
        double upper = 0.44;
        path.append(new Ellipse2D.Double(x(0.08), y(0), WIDE * 0.84, HIGH * upper), false);
        path.append(new Ellipse2D.Double(x(0), y(upper), WIDE, HIGH * (1 - upper)), false);
        return path;
    }

    private static Shape nine() {
        return AffineTransform.getRotateInstance(Math.PI).createTransformedShape(six());
    }
}
