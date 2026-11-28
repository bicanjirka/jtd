package td.path;

/**
 * Angles in board pixels, in {@code Graphics2D.rotate} convention: {@code 0} along {@code +X}, increasing
 * toward {@code +Y}.
 */
public final class Bearing {

    private static final double TWO_PI = Math.PI * 2;

    private Bearing() {
    }

    /** The angle from one point to another. */
    public static double between(double fromX, double fromY, double toX, double toY) {
        return Math.atan2(toY - fromY, toX - fromX);
    }

    /** Wraps to {@code [-PI, PI)}. */
    public static double normalized(double radians) {
        double wrapped = radians % TWO_PI;
        if (wrapped < -Math.PI) {
            wrapped += TWO_PI;
        } else if (wrapped >= Math.PI) {
            wrapped -= TWO_PI;
        }
        return wrapped;
    }
}
