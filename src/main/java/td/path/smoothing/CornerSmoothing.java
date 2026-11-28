package td.path.smoothing;

import td.path.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * Rounds corners: pulls back from each interior corner by a fraction of the shorter leg and has its
 * {@link CornerCurve} draw the curve between. Straight corners and near-reversals are left as they are.
 */
public final class CornerSmoothing implements PathSmoothing {

    private static final double COLLINEAR_ANGLE_RADIANS = 1e-6;
    // A turn sharper than this (nearly a dead-end U-turn) is left unrounded, since a
    // tangent-circle/curve construction can't handle a near-total reversal cleanly.
    private static final double MIN_TURN_ANGLE_RADIANS = Math.toRadians(10);

    private final double cornerPull;
    private final int samplesPerCorner;
    private final CornerCurve curve;

    /**
     * @param cornerPull       fraction, in (0, 0.5], of the shorter adjacent leg to pull back;
     * relative, so neighbouring corners never overlap
     * @param samplesPerCorner points sampled along each corner's curve
     */
    private CornerSmoothing(double cornerPull, int samplesPerCorner, CornerCurve curve) {
        if (cornerPull <= 0 || cornerPull > 0.5) {
            throw new IllegalArgumentException("cornerPull must be in (0, 0.5], was " + cornerPull);
        }
        if (samplesPerCorner < 1) {
            throw new IllegalArgumentException("samplesPerCorner must be at least 1, was " + samplesPerCorner);
        }
        this.cornerPull = cornerPull;
        this.samplesPerCorner = samplesPerCorner;
        this.curve = curve;
    }

    /** Rounds each corner with a circular arc tangent to both legs at the pullback points. */
    public static CornerSmoothing arc(double cornerPull, int samplesPerCorner) {
        return new CornerSmoothing(cornerPull, samplesPerCorner, ArcCurve::sample);
    }

    /** Rounds each corner with a quadratic Bezier on the corner: cheaper than an arc, not exactly tangent. */
    public static CornerSmoothing quadraticBezier(double cornerPull, int samplesPerCorner) {
        return new CornerSmoothing(cornerPull, samplesPerCorner, QuadraticBezierCurve::sample);
    }

    private static boolean isDegenerateCorner(Vec2 prev, Vec2 corner, Vec2 next) {
        double v1x = corner.x() - prev.x();
        double v1y = corner.y() - prev.y();
        double v2x = next.x() - corner.x();
        double v2y = next.y() - corner.y();
        double cross = v1x * v2y - v1y * v2x;
        double dot = v1x * v2x + v1y * v2y;
        double turnAngle = Math.atan2(cross, dot);
        return Math.abs(turnAngle) < COLLINEAR_ANGLE_RADIANS || Math.abs(turnAngle) > Math.PI - MIN_TURN_ANGLE_RADIANS;
    }

    private static double distance(Vec2 a, Vec2 b) {
        return Math.hypot(b.x() - a.x(), b.y() - a.y());
    }

    private static Vec2 pointToward(Vec2 from, Vec2 towards, double distance) {
        double dx = towards.x() - from.x();
        double dy = towards.y() - from.y();
        double t = distance / Math.hypot(dx, dy);
        return new Vec2(from.x() + dx * t, from.y() + dy * t);
    }

    @Override
    public List<Vec2> smooth(List<Vec2> pixelPolyline) {
        if (pixelPolyline.size() < 3) {
            return List.copyOf(pixelPolyline);
        }
        List<Vec2> result = new ArrayList<>();
        result.add(pixelPolyline.getFirst());

        for (int i = 1; i < pixelPolyline.size() - 1; i++) {
            Vec2 prev = pixelPolyline.get(i - 1);
            Vec2 corner = pixelPolyline.get(i);
            Vec2 next = pixelPolyline.get(i + 1);

            if (isDegenerateCorner(prev, corner, next)) {
                result.add(corner);
                continue;
            }

            double pullback = this.cornerPull * Math.min(distance(prev, corner), distance(corner, next));
            Vec2 pulledBackBefore = pointToward(corner, prev, pullback);
            Vec2 pulledBackAfter = pointToward(corner, next, pullback);

            result.add(pulledBackBefore);
            result.addAll(this.curve.sample(pulledBackBefore, corner, pulledBackAfter, this.samplesPerCorner));
            result.add(pulledBackAfter);
        }

        result.add(pixelPolyline.getLast());
        return result;
    }
}
