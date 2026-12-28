package td.ui.paint;

import java.util.Arrays;
import java.util.List;

/**
 * The shape of the amber the Warden is held in, and of her as she lies in it, for the boss herself and for the chamber she
 * waits in: six unlike sides broken in three planes up to a flat top, in radii round the middle of its foot.
 */
public final class QueenAmber {

    public static final int SIDES = 6;
    /** The corners round it, foot, belly, shoulder and top: how far out each lies and how high. */
    private static final double[][] OUT = {{0.8, 0.86, 0.78, 0.84, 0.82, 0.78}, {1.0, 1.08, 0.94, 1.04, 1.0, 0.96},
        {0.8, 0.92, 0.76, 0.86, 0.84, 0.74}, {0.44, 0.6, 0.4, 0.5, 0.52, 0.38}};
    private static final double[][] HIGH = {{0, 0, 0, 0, 0, 0}, {0.5, 0.62, 0.46, 0.58, 0.5, 0.6}, {1.12, 1.24, 1.04, 1.16, 1.2, 1.08},
        {1.52, 1.6, 1.46, 1.5, 1.58, 1.52}};
    public static final int BANDS = OUT.length - 1;
    private static final double[] TURN = {0.1, -0.08, 0.06, -0.1, 0.08, -0.04};
    /** One side of her shape in it from above, head to sting, and a wing and half a crown beside it: along her and out from her middle. */
    private static final double[][] BODY = {{0.44, 0.1}, {0.36, 0.18}, {0.2, 0.18}, {0.12, 0.12}, {0.04, 0.2}, {-0.1, 0.18}, {-0.16, 0.13},
        {-0.32, 0.27}, {-0.52, 0.26}, {-0.7, 0.14}, {-0.84, 0.03}};
    private static final double[][] WING = {{0.0, 0.24}, {-0.06, 0.4}, {-0.36, 0.66}, {-0.64, 0.7}, {-0.7, 0.54}, {-0.5, 0.36}, {-0.22, 0.3}};
    private static final double[][] CROWN = {{0.45, 0.21}, {0.78, 0.33}, {0.63, 0.12}, {0.86, 0}};

    private QueenAmber() {
    }

    /** The {@code side}th corner round it at {@code level}, 0 its foot, {@link #BANDS} its top: across, down the screen and up. */
    public static double[] corner(int level, int side) {
        int i = Math.floorMod(side, SIDES);
        double angle = 2 * Math.PI * i / SIDES + TURN[i];
        return new double[] {OUT[level][i] * Math.cos(angle), OUT[level][i] * Math.sin(angle), HIGH[level][i]};
    }

    /** One side of her body, from her head back. */
    public static List<double[]> body() {
        return copied(BODY);
    }

    /** The outline of the wing folded beside it. */
    public static List<double[]> wing() {
        return copied(WING);
    }

    /** One side of her crown, up to the point before her. */
    public static List<double[]> crown() {
        return copied(CROWN);
    }

    private static List<double[]> copied(double[][] outline) {
        return Arrays.stream(outline).map(double[]::clone).toList();
    }
}
