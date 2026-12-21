package td.ui.enemy;

/**
 * The block of ice round a frozen enemy, seen from above: its corners in each of a few variants and how far it reaches,
 * which its frame builder makes room for and its painter draws.
 */
final class IceShape {

    static final int SIDES = 6;
    /** How far the ice reaches from what it encases, as a share of its scale. */
    private static final float RADIUS_SHARE = 1.0f;
    /** The six corners of the ice seen from above, a little uneven so it reads as ice, not a cut gem; a block each turn. */
    private static final double[] CORNERS = {1.0, 0.93, 1.05, 0.96, 1.02, 0.91};
    private static final int VARIANTS = 3;
    /** The flat top, as a share of the ice, turned a little against the facets and set toward the light. */
    private static final double TOP_SHARE = 0.48;
    private static final double TOP_TURN = 0.12;
    private static final double TOP_SHIFT_X = 0.05;
    private static final double TOP_SHIFT_Y = 0.06;

    /** By this share of the thaw its top has melted, and the tint it laid on the body with it. */
    private static final float TOP_MELTED = 0.4f;

    private IceShape() {
    }

    /** How much of the top is left at {@code thawed}, the share of the thaw gone by. */
    static float topLeft(float thawed) {
        return Math.max(0f, 1f - thawed / TOP_MELTED);
    }

    /** How many blocks of ice there are to choose from. */
    static int variants() {
        return VARIANTS;
    }

    /** How far the ice reaches from the middle of what it encases at {@code scale}. */
    static float radius(float scale) {
        return scale * RADIUS_SHARE;
    }

    /** How far ice of {@code variant} stands above the centre of what it encases at {@code scale}. */
    static float above(int variant, float scale) {
        double most = 0;
        for (double[] corner : corners(variant, radius(scale))) {
            most = Math.max(most, -corner[1]);
        }
        return (float) most;
    }

    /** How far ice of {@code variant} reaches below the centre of what it encases at {@code scale}. */
    static float beneath(int variant, float scale) {
        double most = 0;
        for (double[] corner : corners(variant, radius(scale))) {
            most = Math.max(most, corner[1]);
        }
        return (float) most;
    }

    /** How far ice of {@code variant} reaches from the centre of what it encases at {@code scale}, in any direction. */
    static float reach(int variant, float scale) {
        double most = 0;
        for (double[] corner : corners(variant, radius(scale))) {
            most = Math.max(most, Math.hypot(corner[0], corner[1]));
        }
        return (float) most;
    }

    /** The six corners of the ice of {@code variant} at {@code r}, round its middle. */
    static double[][] corners(int variant, double r) {
        double[][] outer = new double[SIDES][];
        for (int i = 0; i < SIDES; i++) {
            double angle = i * Math.PI * 2 / SIDES;
            double k = CORNERS[(i + variant * 2) % SIDES];
            outer[i] = new double[] {Math.cos(angle) * r * k, Math.sin(angle) * r * k};
        }
        return outer;
    }

    /** The corners of the flat top inside the ice of {@code variant} at {@code r}. */
    static double[][] topCorners(int variant, double r) {
        double[][] inner = new double[SIDES][];
        for (int i = 0; i < SIDES; i++) {
            double angle = i * Math.PI * 2 / SIDES + TOP_TURN;
            double k = CORNERS[(i + variant * 2) % SIDES] * TOP_SHARE;
            inner[i] = new double[] {Math.cos(angle) * r * k - TOP_SHIFT_X * r, Math.sin(angle) * r * k - TOP_SHIFT_Y * r};
        }
        return inner;
    }
}
