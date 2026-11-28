package td.path.smoothing;

import td.path.Vec2;

import java.util.List;

/** One corner's curve, the part a {@link CornerSmoothing} varies by. */
@FunctionalInterface
interface CornerCurve {

    /**
     * Samples the curve between the two pullback points, which are equidistant from the corner.
     * Returns interior points only, in order.
     */
    List<Vec2> sample(Vec2 pulledBackBefore, Vec2 corner, Vec2 pulledBackAfter, int samples);
}
