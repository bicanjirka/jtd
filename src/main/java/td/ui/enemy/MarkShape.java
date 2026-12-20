package td.ui.enemy;

import td.ui.paint.Easing;

/** How large a status' mark is on an enemy, and where the flame crown stands: what its painter and what stands over it read. */
final class MarkShape {

    /** A mark's size at the weakest, the middle and the strongest. */
    private static final double WEAK = 0.68;
    private static final double MIDDLING = 1.0;
    private static final double STRONG = 1.42;
    /** A mark is no smaller than on a body of this radius. */
    private static final float LEAST_BODY = 6f;
    /** In the enemy's radii: how far above its middle a crown stands, and how large it is; and how tall, in its own size. */
    static final double CROWN_FOOT = 0.62;
    private static final double CROWN_SIZE = 0.72;
    private static final double CROWN_TALL = 1.5;

    private MarkShape() {
    }

    /** The radius the marks of an enemy {@code hull} large go by. */
    static float body(float hull) {
        return Math.max(LEAST_BODY, hull);
    }

    /** How large a mark shows at {@code amount} (0 to 1): one of three sizes, easing from one into the next. */
    static double sizeAt(float amount) {
        return WEAK + (MIDDLING - WEAK) * Easing.inOut(0.28, 0.38, amount)
                + (STRONG - MIDDLING) * Easing.inOut(0.61, 0.71, amount);
    }

    static double crownSize(float hull, float amount) {
        return body(hull) * CROWN_SIZE * sizeAt(amount);
    }

    /** How far above the middle of an enemy {@code hull} large its crown reaches. */
    static float crownAbove(float hull, float amount) {
        return (float) (body(hull) * CROWN_FOOT + crownSize(hull, amount) * CROWN_TALL);
    }
}
