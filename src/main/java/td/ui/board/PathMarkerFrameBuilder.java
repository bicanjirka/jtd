package td.ui.board;

import td.path.ArcLengthPath;
import td.path.Path;
import td.path.PathColor;
import td.path.PathPose;
import td.ui.render.PathMarkerBrightness;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PathMarkerShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes each path as a dim dash trail tracing its whole course and soft chevrons travelling along it, placed by arc
 * length along its real geometry - the same {@link ArcLengthPath} enemies walk. The chevrons pulse gently as they go,
 * fainter at their low point. Each layer's look is one {@link MarkerStyle} constant, and every marker has a facing.
 */
final class PathMarkerFrameBuilder {

    // Half a baseline enemy's pace at normal speed; deliberately not derived from simulation
    // constants.
    private static final float MOVING_CELLS_PER_SECOND = 0.4f;

    private static final MarkerStyle STATIC =
            MarkerStyle.of(PathMarkerShape.DASH, PathMarkerBrightness.STATIC, 0.5f, 0.053f);
    private static final MarkerStyle MOVING =
            MarkerStyle.of(PathMarkerShape.CHEVRON, PathMarkerBrightness.MOVING, 1.5f, 0.14f);
    /** A chevron's pulse: its strength at the low point, its pace in radians a second, and how it runs along the lane. */
    private static final float PULSE_LOW = 0.55f;
    private static final double PULSE_PACE = 1.6;
    private static final double PULSE_PER_CELL = 0.7;

    private PathMarkerFrameBuilder() {
    }

    static List<PathMarkerDraw> build(Path path, PathColor color, int scale, double animationSeconds) {
        Optional<ArcLengthPath> arcLengthPath = ArcLengthPath.of(path);
        if (arcLengthPath.isEmpty()) {
            return List.of();
        }
        ArcLengthPath polyline = arcLengthPath.get();
        List<PathMarkerDraw> draws = new ArrayList<>();
        addLayer(draws, polyline, color, scale, STATIC, 0.0, animationSeconds);
        addLayer(draws, polyline, color, scale, MOVING, animationSeconds * MOVING_CELLS_PER_SECOND * scale,
                animationSeconds);
        return draws;
    }

    private static void addLayer(List<PathMarkerDraw> draws, ArcLengthPath polyline, PathColor color, int scale,
            MarkerStyle style, double offset, double seconds) {
        float targetSpacing = style.spacingCells() * scale;
        int count = Math.max(1, (int) Math.round(polyline.totalLength() / targetSpacing));
        // Total length over count keeps spacing uniform with no seam at the wrap.
        double spacing = polyline.totalLength() / (double) count;
        float size = style.sizeCells() * scale;
        for (int i = 0; i < count; i++) {
            double along = mod(i * spacing + offset, polyline.totalLength());
            PathPose pose = polyline.poseAt(along);
            draws.add(new PathMarkerDraw(style.shape(), style.brightness(), color, (float) pose.position().x(),
                    (float) pose.position().y(), pose.facingRadians(), size, strengthOf(style, along / scale, seconds)));
        }
    }

    /** The trail holds still; a chevron {@code cells} along the lane pulses, the pulse running down the lane. */
    private static float strengthOf(MarkerStyle style, double cells, double seconds) {
        if (style.brightness() == PathMarkerBrightness.STATIC) {
            return 1f;
        }
        double wave = 0.5 + 0.5 * Math.sin(seconds * PULSE_PACE - cells * PULSE_PER_CELL);
        return (float) (PULSE_LOW + (1 - PULSE_LOW) * wave);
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
