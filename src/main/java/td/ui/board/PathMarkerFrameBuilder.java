package td.ui.board;

import td.path.ArcLengthPath;
import td.path.PathColor;
import td.path.PathPose;
import td.ui.render.PathMarkerBrightness;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PathMarkerShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes each path as a dim dash trail tracing its whole course and chevrons travelling along it, placed by arc length
 * along its real geometry - the same {@link ArcLengthPath} enemies walk. Each layer's look is one {@link MarkerStyle}
 * constant, and every marker has a facing.
 */
final class PathMarkerFrameBuilder {

    // Half a baseline enemy's pace at normal speed; deliberately not derived from simulation
    // constants.
    private static final float MOVING_CELLS_PER_SECOND = 0.4f;

    private static final MarkerStyle STATIC =
            MarkerStyle.of(PathMarkerShape.DASH, PathMarkerBrightness.STATIC, 0.5f, 0.053f);
    private static final MarkerStyle MOVING =
            MarkerStyle.of(PathMarkerShape.CHEVRON, PathMarkerBrightness.MOVING, 3f, 0.112f);

    private PathMarkerFrameBuilder() {
    }

    /** The markers of every lane {@code lanes} has, in their order. */
    static List<PathMarkerDraw> build(LaneSketch lanes, int scale, double animationSeconds) {
        List<PathMarkerDraw> draws = new ArrayList<>();
        for (LaneSketch.Course course : lanes.courses()) {
            addLayer(draws, course.line(), course.color(), scale, STATIC, 0.0);
            addLayer(draws, course.line(), course.color(), scale, MOVING, animationSeconds * MOVING_CELLS_PER_SECOND * scale);
        }
        return draws;
    }

    private static void addLayer(List<PathMarkerDraw> draws, ArcLengthPath polyline, PathColor color, int scale,
            MarkerStyle style, double offset) {
        float targetSpacing = style.spacingCells() * scale;
        int count = Math.max(1, (int) Math.round(polyline.totalLength() / targetSpacing));
        // Total length over count keeps spacing uniform with no seam at the wrap.
        double spacing = polyline.totalLength() / (double) count;
        float size = style.sizeCells() * scale;
        for (int i = 0; i < count; i++) {
            double along = mod(i * spacing + offset, polyline.totalLength());
            PathPose pose = polyline.poseAt(along);
            draws.add(new PathMarkerDraw(style.shape(), style.brightness(), color, (float) pose.position().x(),
                    (float) pose.position().y(), pose.facingRadians(), size, 1f));
        }
    }

    private static double mod(double value, double modulus) {
        double remainder = value % modulus;
        return remainder < 0 ? remainder + modulus : remainder;
    }

    /** One layer's symbol, spacing, size and brightness; the colour comes from the path. */
    private record MarkerStyle(PathMarkerShape shape, PathMarkerBrightness brightness, float spacingCells, float sizeCells) {
        static MarkerStyle of(PathMarkerShape shape, PathMarkerBrightness brightness, float spacingCells, float sizeCells) {
            return new MarkerStyle(shape, brightness, spacingCells, sizeCells);
        }
    }
}
