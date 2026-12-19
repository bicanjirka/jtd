package td.ui.board;

import td.path.Vec2;
import td.ui.render.LaneEndDraw;
import td.ui.render.PlacedDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * The ends of the lanes an Alarm lights: while one sounds, the end of every lane an enemy stands at, hidden or not, is
 * one flat band that breathes, and no enemy is marked.
 */
final class LaneEndFrameBuilder {

    /** How wide the band is, in cells. */
    private static final float WIDTH_CELLS = 0.62f;
    /** One breath, in seconds on the wall clock, and how much of its light the band lets go at its lowest. */
    private static final double BREATH_SECONDS = 1.4;
    private static final float BREATH_DEPTH = 0.3f;

    private LaneEndFrameBuilder() {
    }

    /** A band along the end of each of {@code lanes}' lanes that {@code lit} lets through, at {@code scale} pixels a cell. */
    static List<PlacedDraw> build(LaneSketch lanes, IntPredicate lit, int scale, double animationSeconds) {
        List<PlacedDraw> bands = new ArrayList<>();
        float strength = 1f - BREATH_DEPTH * (0.5f - 0.5f * (float) Math.cos(2 * Math.PI * animationSeconds / BREATH_SECONDS));
        for (int lane = 0; lane < lanes.laneCount(); lane++) {
            List<Vec2> end = lanes.endOf(lane);
            if (!end.isEmpty() && lit.test(lane)) {
                bands.add(PlacedDraw.of(new LaneEndDraw(end, WIDTH_CELLS * scale, strength), 0f));
            }
        }
        return bands;
    }
}
